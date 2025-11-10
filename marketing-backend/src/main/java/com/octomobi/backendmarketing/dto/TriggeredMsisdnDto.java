package com.octomobi.backendmarketing.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TriggeredMsisdnDto {
    private Long id;
    private Long campaignId;
    private String msisdn;
    private String variables;
    private String tarType;
    private String template;
    private String queues;
    private String shortCode;
}