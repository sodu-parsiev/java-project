package com.octomobi.backendmarketing.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME,
        property = "type")
@JsonSubTypes(
        {
                @JsonSubTypes.Type(name = "feedback", value = FeedbackEvent.class),
                @JsonSubTypes.Type(name = "delivery", value = DeliveryEvent.class)
        }
)
abstract public class Event {

    public enum EventType {
        DELIVERY,
        FEEDBACK
    }
    abstract public int getCampaignId();
    abstract public String getMsisdn();

    @JsonIgnore
    abstract public EventType getEventType();


}
