package com.pakskiy.smpp.dto;

import com.cloudhopper.smpp.SmppBindType;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SmppClientEntityDataDto {
    private String host;
    private int port;
    private String systemId;
    private String password;
    private int connectionTimeout;
    private int windowSize;
    private String systemType;
    private int bindTimeout;
    private int windowWaitTimeout;
    private int requestExpiryTimeout;
    private int windowMonitorInterval;
    private long writeTimeout;
    private String incomingQueue;
    private String outgoingQueue;
    private Long createdBy;

    public ClientConfigDto toClientConfigDto(SmppBindType bindType) {
        return ClientConfigDto.builder()
                .host(host)
                .port(port)
                .systemId(systemId)
                .password(password)
                .bindType(bindType)
                .connectionTimeout(connectionTimeout)
                .requestExpiryTimeout(requestExpiryTimeout)
                .windowSize(windowSize)
                .windowSize(windowSize)
                .systemType(systemType)
                .bindTimeout(bindTimeout)
                .writeTimeout(writeTimeout)
                .build();
    }
}
