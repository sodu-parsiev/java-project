package com.pakskiy.smpp.dto;

import com.cloudhopper.smpp.SmppBindType;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ClientConfigDto {
    private String host;
    private int port;
    private String systemId;
    private String password;
    private SmppBindType bindType;
    private int connectionTimeout;
    private int requestExpiryTimeout;
    private int windowSize;
    private String systemType;
    private int bindTimeout;
    private long writeTimeout;
}
