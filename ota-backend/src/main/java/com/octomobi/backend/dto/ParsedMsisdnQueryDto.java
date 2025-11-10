package com.octomobi.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class ParsedMsisdnQueryDto {
    private Long id;
    private Long campaign_id;
    private String msisdn;
    private short spi;
    private byte kic;
    private byte[] kicData;
    private byte kid;
    private byte[] kidData;
    private byte iccid;
    private String aid;
    private List<CommandDto> cachedCommandList;
    private List<ParsedAppletDto> cachedAppletList;
}
