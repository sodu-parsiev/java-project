package com.octomobi.backend.service.session;

import lombok.NonNull;


public record SessionResultData(
    int campaignId,
    int sessionId,
    @NonNull String shortNumber,
    @NonNull String msisdn,
    long expectedCntr, // always 5 bytes
    @NonNull SessionState state,
    Byte scStatus,
    Short swStatus,
    Long actualCntr
) {}