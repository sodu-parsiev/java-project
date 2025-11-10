package com.pakskiy.smpp.dto;

import com.cloudhopper.smpp.SmppBindType;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientResponseDto {
    private Long id;

    @NotBlank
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

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    private String status;

    @NotNull
    @Positive
    private Long createdBy;
}