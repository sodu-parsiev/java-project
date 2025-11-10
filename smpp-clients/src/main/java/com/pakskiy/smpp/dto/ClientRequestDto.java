package com.pakskiy.smpp.dto;

import com.cloudhopper.smpp.SmppBindType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClientRequestDto {
    private Long id;

    private String name;

    @NotBlank
    private String smscName;

    @NotBlank
    private String host;

    @Min(1)
    private int port;

    @NotBlank
    private String systemId;

    @NotBlank
    private String password;

    @NotNull
    private SmppBindType bindType; // TRANSMITTER, RECEIVER, TRANSCEIVER

    @Min(1000)
    private int connectionTimeout;

    @Min(1)
    private int windowSize;

    private String systemType;

    @Min(1000)
    private int bindTimeout;

    @Min(1000)
    private int windowWaitTimeout;

    @Min(1000)
    private int requestExpiryTimeout;

    @Min(1000)
    private int windowMonitorInterval;

    @Min(1000)
    private long writeTimeout;

    private String incomingQueue;  // For TRANSMITTER and TRANSCEIVER

    private String outgoingQueue; // For RECEIVER and TRANSCEIVER

    @NotNull
    @Positive
    private Long createdBy;

    public ClientConfigDto toClientConfigDto() {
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
