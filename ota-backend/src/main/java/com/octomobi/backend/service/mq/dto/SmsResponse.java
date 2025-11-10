package com.octomobi.backend.service.mq.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NonNull;
import lombok.extern.jackson.Jacksonized;

import java.io.Serializable;
import java.time.LocalDateTime;


@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes(value = {
        @JsonSubTypes.Type(value = SmsResponse.Submit.class, name = "submit"),
        @JsonSubTypes.Type(value = SmsResponse.Delivery.class, name = "delivery")})
public abstract class SmsResponse implements Serializable{
    @EqualsAndHashCode(callSuper = true)
    @Data
    @Builder
    @Jacksonized
    public static class Submit extends SmsResponse {
            private final @NonNull String shortNumber;
            private final @NonNull String msisdn;
            private final @NonNull String data;
    }

    @EqualsAndHashCode(callSuper = true)
    @Data
    @Builder
    @Jacksonized
    public static class Delivery extends SmsResponse{
            private final @NonNull String shortNumber;
            private final @NonNull String msisdn;
            private final String correlationId;
            private final @NonNull String messageId;
            private final @NonNull LocalDateTime submitDateTime;
            private final @NonNull LocalDateTime doneDateTime;
            private final @NonNull String status;
            private final @NonNull String originData;
        }
}