package com.octomobi.backendmarketing.service.session.storage;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NonNull;
import lombok.ToString;

import java.time.LocalDateTime;

@ToString
public class PushData {
    @Getter
    private final int campaignId;
    @Getter
    private final @NonNull LocalDateTime pushQueued;
    @Getter
    private final @NonNull String msisdn;

    @Getter
    private final int deliveryCounter;

    @Getter
    private final String apiKey;
    @JsonCreator
    public  PushData(
            @JsonProperty("campaignId") int campaignId,
            @JsonProperty("pushQueued") @NonNull LocalDateTime pushQueued,
            @JsonProperty("msisdn") @NonNull String  msisdn,
            @JsonProperty("deliveryCounter") int deliveryCounter,
            @JsonProperty("apiKey") String apiKey
    ) {
        this.pushQueued = pushQueued;
        this.campaignId = campaignId;
        this.msisdn = msisdn;
        this.deliveryCounter = deliveryCounter;
        this.apiKey = apiKey;
    }
}
