package com.octomobi.backendmarketing.service.session.task;

import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public class TaskData {
    private final @NonNull int campaignId;
    private final @NonNull String msisdn;
    private final @NonNull String shortNumber;
    private final String apiKey;
}
