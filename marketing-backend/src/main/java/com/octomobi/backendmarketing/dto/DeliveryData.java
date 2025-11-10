package com.octomobi.backendmarketing.dto;

import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;



@RequiredArgsConstructor
@Getter
public class DeliveryData {

    private final @NonNull LocalDateTime submitDateTime;

    private final @NonNull LocalDateTime doneDateTime;

    private final @NonNull String state;

}
