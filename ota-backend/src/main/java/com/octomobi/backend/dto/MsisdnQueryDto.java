package com.octomobi.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class MsisdnQueryDto {
    private Long id;
    private Long campaignId;
    private String msisdn;
    private String kic;
    private String kid;
    private String iccid;
    private String aid;
    private Integer counter;
}
