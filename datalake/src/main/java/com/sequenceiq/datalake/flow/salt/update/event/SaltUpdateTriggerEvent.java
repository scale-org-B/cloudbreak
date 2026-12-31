package com.sequenceiq.datalake.flow.salt.update.event;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.sequenceiq.cloudbreak.common.event.AcceptResult;
import com.sequenceiq.cloudbreak.common.json.JsonIgnoreDeserialization;
import com.sequenceiq.cloudbreak.eventbus.Promise;
import com.sequenceiq.datalake.flow.SdxEvent;

public class SaltUpdateTriggerEvent extends SdxEvent {

    private final boolean skipHighstate;

    public SaltUpdateTriggerEvent(Long sdxId, String userId) {
        super(sdxId, userId);
        skipHighstate = false;
    }

    public SaltUpdateTriggerEvent(String selector, Long sdxId, String userId, Promise<AcceptResult> accepted) {
        super(selector, sdxId, userId, accepted);
        this.skipHighstate = false;
    }

    @JsonCreator
    public SaltUpdateTriggerEvent(
            @JsonProperty("selector") String selector,
            @JsonProperty("resourceId") Long sdxId,
            @JsonProperty("userId") String userId,
            @JsonIgnoreDeserialization @JsonProperty("accepted") Promise<AcceptResult> accepted,
            @JsonProperty("skipHighstate") boolean skipHighstate) {
        super(selector, sdxId, userId, accepted);
        this.skipHighstate = skipHighstate;
    }

    public boolean isSkipHighstate() {
        return skipHighstate;
    }

    @Override
    public String toString() {
        return "SaltUpdateTriggerEvent{" +
                "skipHighstate=" + skipHighstate +
                "} " + super.toString();
    }
}
