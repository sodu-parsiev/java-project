package com.pakskiy.smpp.model;

import com.cloudhopper.smpp.SmppBindType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pakskiy.smpp.dto.ClientResponseDto;
import com.pakskiy.smpp.dto.SmppClientEntityDataDto;
import jakarta.persistence.*;
import lombok.*;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;

@Entity
@Table(name = "smpp_clients")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Slf4j
public class SmppClientEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false)
    private String smscName;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private SmppBindType bindType;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String data;  // save JSON-configuration

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Column(nullable = false)
    private Long createdBy;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = null;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    private static final ObjectMapper objectMapper = new ObjectMapper();

    public ClientResponseDto toClientResponseDto() {
        try {
            SmppClientEntityDataDto dataDto = objectMapper.readValue(data, SmppClientEntityDataDto.class);
            return ClientResponseDto.builder()
                    .id(id)
                    .name(name)
                    .smscName(smscName)
                    .host(dataDto.getHost())
                    .port(dataDto.getPort())
                    .systemId(dataDto.getSystemId())
                    .password(dataDto.getPassword())
                    .bindType(bindType)
                    .connectionTimeout(dataDto.getConnectionTimeout())
                    .windowSize(dataDto.getWindowSize())
                    .systemType(dataDto.getSystemType())
                    .windowWaitTimeout(dataDto.getWindowWaitTimeout())
                    .requestExpiryTimeout(dataDto.getRequestExpiryTimeout())
                    .windowMonitorInterval(dataDto.getWindowMonitorInterval())
                    .writeTimeout(dataDto.getWriteTimeout())
                    .incomingQueue(dataDto.getIncomingQueue())
                    .outgoingQueue(dataDto.getOutgoingQueue())
                    .createdAt(createdAt)
                    .updatedAt(updatedAt)
                    .createdBy(createdBy)
                    .bindTimeout(dataDto.getBindTimeout())
                    .build();
        } catch (Exception e) {
            log.error("Error while parsing data: {}", e.getMessage(), e);
            return null;
        }
    }
}
