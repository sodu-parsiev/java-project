package com.octomobi.backendmarketing.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NonNull;
import lombok.ToString;


@ToString
public class FeedbackEvent extends Event {

    @JsonCreator
    public FeedbackEvent(
            @JsonProperty("campaignId") int campaignId,
            @JsonProperty("msisdn") @NonNull String msisdn,
            @JsonProperty("feedbackId") byte feedbackId) {

        this.campaignId = campaignId;
        this.msisdn = msisdn;
        this.feedbackId = feedbackId;
    }
    private final  int campaignId;
    private final @NonNull String msisdn;
    @Getter
    private final byte feedbackId;

    @Override
    public int getCampaignId() {
        return campaignId;
    }
    @Override
    public String getMsisdn() {
        return msisdn;
    }

    @Override
    public EventType getEventType() {
        return EventType.FEEDBACK;
    }


}
