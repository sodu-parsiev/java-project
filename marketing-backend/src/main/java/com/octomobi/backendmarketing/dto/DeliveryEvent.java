package com.octomobi.backendmarketing.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NonNull;
import lombok.ToString;

import java.time.LocalDateTime;


@ToString
public class DeliveryEvent extends Event {
    private final  int campaignId;
    private final @NonNull String msisdn;


    @Getter
    private final @NonNull LocalDateTime pushSentDateTime;

    @Getter
    private final @NonNull LocalDateTime receivedDateTime;

    @Getter
    private final @NonNull String deliveryStatus;

    @Getter
    private final String apiKey;

    @JsonCreator
    public DeliveryEvent(
            @JsonProperty("campaignId") int campaignId,
            @JsonProperty("msisdn") @NonNull String msisdn,
            @JsonProperty("pushSentDateTime") @NonNull LocalDateTime pushSentDateTime,
            @JsonProperty("receivedDateTime") @NonNull LocalDateTime receivedDateTime,
            @JsonProperty("deliveryStatus") @NonNull String deliveryStatus,
            @JsonProperty("apiKey") String apiKey
            ) {

        this.campaignId = campaignId;
        this.msisdn = msisdn;
        this.pushSentDateTime = pushSentDateTime;
        this.receivedDateTime = receivedDateTime;
        this.deliveryStatus = deliveryStatus;
        this.apiKey = apiKey;
    }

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
        return EventType.DELIVERY;
    }


}
