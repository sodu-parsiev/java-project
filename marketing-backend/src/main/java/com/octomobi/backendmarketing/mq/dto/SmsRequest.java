package com.octomobi.backendmarketing.mq.dto;


import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.NonNull;

import java.io.Serializable;

public record SmsRequest(
        @JsonProperty("correlationId")@NonNull String correlationId,
        @JsonProperty("shortNumber") @NonNull String shortNumber,
        @JsonProperty("msisdn") @NonNull String msisdn,
        @JsonProperty("data") @NonNull String data

) implements Serializable {
}
