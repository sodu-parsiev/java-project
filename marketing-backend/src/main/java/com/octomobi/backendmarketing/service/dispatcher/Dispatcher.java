package com.octomobi.backendmarketing.service.dispatcher;

import lombok.NonNull;

import java.time.LocalDateTime;

public interface Dispatcher {
    void dispatchSubmit(
            @NonNull String msisdn,
            @NonNull String shortNumber,
            @NonNull String data
    );
    void dispatchDelivery(
            @NonNull String shortNumber,
            @NonNull String msisdn,
            String correlationId,
            @NonNull String messageId,
            @NonNull LocalDateTime submitDateTime,
            @NonNull LocalDateTime doneDateTime,
            @NonNull String status,
            @NonNull String data
    );
}
