package com.sequenceiq.freeipa.api.v1.freeipa.stack.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.sequenceiq.freeipa.api.v1.freeipa.stack.model.common.BaseFlowIdentifierResponse;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ModifySeLinuxResponse extends BaseFlowIdentifierResponse {

    @Override
    public String toString() {
        return "SetSeLinuxToEnforcingResponse {flowIdentifier=" + super.toString() + "}";
    }
}
