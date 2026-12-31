package com.sequenceiq.freeipa.converter.cloud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sequenceiq.cloudbreak.cloud.model.CloudResource;
import com.sequenceiq.cloudbreak.common.json.Json;
import com.sequenceiq.common.api.type.CommonStatus;
import com.sequenceiq.common.api.type.LoadBalancerTypeAttribute;
import com.sequenceiq.common.api.type.ResourceType;
import com.sequenceiq.freeipa.entity.Resource;
import com.sequenceiq.freeipa.service.resource.ResourceAttributeUtil;

@ExtendWith(MockitoExtension.class)
class ResourceToCloudResourceConverterTest {

    private static final String AVAILABILITY_ZONE = "us-west2-c";

    @Mock
    private ResourceAttributeUtil resourceAttributeUtil;

    @Mock
    private Resource resource;

    @InjectMocks
    private ResourceToCloudResourceConverter underTest;

    @Test
    void testConvert() {
        when(resourceAttributeUtil.getTypedAttributes(resource)).thenReturn(Optional.of("test"));
        when(resource.getResourceType()).thenReturn(ResourceType.GCP_INSTANCE);
        when(resource.getResourceName()).thenReturn("test");
        when(resource.getResourceStatus()).thenReturn(CommonStatus.CREATED);
        when(resource.getAvailabilityZone()).thenReturn(AVAILABILITY_ZONE);
        CloudResource cloudResource = underTest.convert(resource);
        assertEquals(AVAILABILITY_ZONE, cloudResource.getAvailabilityZone());
    }

    @Test
    void testConvertShouldPreserveExtraAttributeFieldsAsParameters() {
        String jsonContent = "{\"name\":\"PRIVATE\",\"attributeType\":\"com.sequenceiq.common.api.type.LoadBalancerTypeAttribute\","
                + "\"hcport\":{\"path\":\"/lb-health-check\",\"port\":5080,\"protocol\":\"HTTPS\",\"interval\":10,\"probeDownThreshold\":2}}";
        Json attributes = new Json(jsonContent);

        when(resourceAttributeUtil.getTypedAttributes(resource)).thenReturn(Optional.of(LoadBalancerTypeAttribute.PRIVATE));
        when(resource.getResourceType()).thenReturn(ResourceType.GCP_HEALTH_CHECK);
        when(resource.getResourceName()).thenReturn("test-hc");
        when(resource.getResourceStatus()).thenReturn(CommonStatus.CREATED);
        when(resource.getAttributes()).thenReturn(attributes);

        CloudResource cloudResource = underTest.convert(resource);

        assertEquals(LoadBalancerTypeAttribute.PRIVATE, cloudResource.getParameter(CloudResource.ATTRIBUTES, LoadBalancerTypeAttribute.class));
        assertNotNull(cloudResource.getParameter("hcport", Map.class));
        Map<String, Object> hcportMap = cloudResource.getParameter("hcport", Map.class);
        assertEquals("/lb-health-check", hcportMap.get("path"));
        assertEquals(5080, hcportMap.get("port"));
    }

    @Test
    void testConvertShouldExcludeAttributeTypeFromParameters() {
        String jsonContent = "{\"name\":\"PRIVATE\",\"attributeType\":\"com.sequenceiq.common.api.type.LoadBalancerTypeAttribute\","
                + "\"hcport\":5080}";
        Json attributes = new Json(jsonContent);

        when(resourceAttributeUtil.getTypedAttributes(resource)).thenReturn(Optional.of(LoadBalancerTypeAttribute.PRIVATE));
        when(resource.getResourceType()).thenReturn(ResourceType.GCP_RESERVED_IP);
        when(resource.getResourceName()).thenReturn("test-ip");
        when(resource.getResourceStatus()).thenReturn(CommonStatus.CREATED);
        when(resource.getAttributes()).thenReturn(attributes);

        CloudResource cloudResource = underTest.convert(resource);

        assertNull(cloudResource.getParameter("attributeType", String.class));
        assertEquals(5080, cloudResource.getParameter("hcport", Integer.class));
    }

    @Test
    void testConvertShouldHandleNullAttributes() {
        when(resourceAttributeUtil.getTypedAttributes(resource)).thenReturn(Optional.empty());
        when(resource.getResourceType()).thenReturn(ResourceType.GCP_INSTANCE);
        when(resource.getResourceName()).thenReturn("test");
        when(resource.getResourceStatus()).thenReturn(CommonStatus.CREATED);
        when(resource.getAttributes()).thenReturn(null);

        CloudResource cloudResource = underTest.convert(resource);

        assertNotNull(cloudResource);
        assertEquals("test", cloudResource.getName());
    }

    @Test
    void testConvertShouldHandleEmptyJsonAttributes() {
        Json attributes = new Json("{}");

        when(resourceAttributeUtil.getTypedAttributes(resource)).thenReturn(Optional.empty());
        when(resource.getResourceType()).thenReturn(ResourceType.GCP_INSTANCE);
        when(resource.getResourceName()).thenReturn("test");
        when(resource.getResourceStatus()).thenReturn(CommonStatus.CREATED);
        when(resource.getAttributes()).thenReturn(attributes);

        CloudResource cloudResource = underTest.convert(resource);

        assertNotNull(cloudResource);
        assertEquals("test", cloudResource.getName());
    }
}
