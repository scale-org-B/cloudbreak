package com.sequenceiq.freeipa.flow.freeipa.loadbalancer.handler;

import static com.sequenceiq.freeipa.service.config.FreeIpaDomainUtils.getKdcHost;
import static com.sequenceiq.freeipa.service.config.FreeIpaDomainUtils.getKerberosHost;
import static com.sequenceiq.freeipa.service.config.FreeIpaDomainUtils.getLdapHost;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.inject.Inject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.sequenceiq.cloudbreak.PemDnsEntryCreateOrUpdateException;
import com.sequenceiq.cloudbreak.common.event.Selectable;
import com.sequenceiq.cloudbreak.eventbus.Event;
import com.sequenceiq.flow.event.EventSelectorUtil;
import com.sequenceiq.flow.reactor.api.handler.ExceptionCatcherEventHandler;
import com.sequenceiq.flow.reactor.api.handler.HandlerEvent;
import com.sequenceiq.freeipa.api.v1.dns.model.AddDnsCnameRecordRequest;
import com.sequenceiq.freeipa.client.FreeIpaClient;
import com.sequenceiq.freeipa.client.FreeIpaClientException;
import com.sequenceiq.freeipa.entity.FreeIpa;
import com.sequenceiq.freeipa.entity.LoadBalancer;
import com.sequenceiq.freeipa.entity.Stack;
import com.sequenceiq.freeipa.flow.freeipa.common.FailureType;
import com.sequenceiq.freeipa.flow.freeipa.loadbalancer.event.LoadBalancerCreationFailureEvent;
import com.sequenceiq.freeipa.flow.freeipa.loadbalancer.event.update.LoadBalancerDomainUpdateRequest;
import com.sequenceiq.freeipa.flow.freeipa.loadbalancer.event.update.LoadBalancerDomainUpdateSuccess;
import com.sequenceiq.freeipa.service.freeipa.FreeIpaClientFactory;
import com.sequenceiq.freeipa.service.freeipa.FreeIpaService;
import com.sequenceiq.freeipa.service.freeipa.dns.DnsRecordService;
import com.sequenceiq.freeipa.service.loadbalancer.FreeIpaLoadBalancerDomainService;
import com.sequenceiq.freeipa.service.loadbalancer.FreeIpaLoadBalancerService;
import com.sequenceiq.freeipa.service.stack.StackService;

@Component
public class LoadBalancerDomainUpdateHandler extends ExceptionCatcherEventHandler<LoadBalancerDomainUpdateRequest> {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoadBalancerDomainUpdateHandler.class);

    @Inject
    private StackService stackService;

    @Inject
    private FreeIpaService freeIpaService;

    @Inject
    private FreeIpaClientFactory freeIpaClientFactory;

    @Inject
    private FreeIpaLoadBalancerService freeIpaLoadBalancerService;

    @Inject
    private DnsRecordService dnsRecordService;

    @Inject
    private FreeIpaLoadBalancerDomainService loadBalancerDomainService;

    @Override
    protected Selectable defaultFailureEvent(Long resourceId, Exception e, Event<LoadBalancerDomainUpdateRequest> event) {
        return new LoadBalancerCreationFailureEvent(resourceId, FailureType.ERROR, e);
    }

    @Override
    protected Selectable doAccept(HandlerEvent<LoadBalancerDomainUpdateRequest> event) {
        Long stackId = event.getData().getResourceId();
        Stack stack = stackService.getByIdWithListsInTransaction(stackId);
        FreeIpa freeIpa = freeIpaService.findByStack(stack);

        try {
            FreeIpaClient freeIpaClient = freeIpaClientFactory.getFreeIpaClientForStack(stack);
            LoadBalancer loadBalancer = freeIpaLoadBalancerService.getByStackId(stackId);
            Set<AddDnsCnameRecordRequest> requests = Stream.of(getKdcHost(), getKerberosHost(), getLdapHost())
                    .map(cname -> getAddDnsCnameRecordRequest(cname, freeIpa.getDomain(), loadBalancer.getFqdn()))
                    .collect(Collectors.toSet());

            dnsRecordService.addOrUpdateMultipleDnsCnameRecords(freeIpa, freeIpaClient, requests);
            loadBalancerDomainService.registerLbDomain(stackId);
            return new LoadBalancerDomainUpdateSuccess(stackId);
        } catch (FreeIpaClientException | PemDnsEntryCreateOrUpdateException e) {
            LOGGER.error("Failed to update FreeIPA load balancer domain", e);
            return new LoadBalancerCreationFailureEvent(stackId, FailureType.ERROR, e);
        }
    }

    private static AddDnsCnameRecordRequest getAddDnsCnameRecordRequest(String cname, String domain, String loadBalancerFqdn) {
        AddDnsCnameRecordRequest request = new AddDnsCnameRecordRequest();
        request.setDnsZone(domain);
        request.setCname(cname);
        request.setTargetFqdn(loadBalancerFqdn);
        request.setForce(true);
        return request;
    }

    @Override
    public String selector() {
        return EventSelectorUtil.selector(LoadBalancerDomainUpdateRequest.class);
    }
}
