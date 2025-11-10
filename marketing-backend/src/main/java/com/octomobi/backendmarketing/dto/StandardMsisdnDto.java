package com.octomobi.backendmarketing.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class StandardMsisdnDto {
    private Long id;
    private Long campaignId;
    private String msisdn;
    private String variables;
}