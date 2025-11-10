package com.octomobi.backendmarketing.dto;

import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;


@RequiredArgsConstructor
@Getter
public class FeedbackData {

    private final @NonNull int campaignId;
    private final @NonNull byte feedbackId;

}
