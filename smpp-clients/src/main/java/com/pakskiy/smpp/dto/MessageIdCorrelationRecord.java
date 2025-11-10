package com.pakskiy.smpp.dto;


import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;

@RedisHash(value = "message2correlation", timeToLive = 3600 * 24 )
public record MessageIdCorrelationRecord(
    @Id
    String messageId,
    String correlationId
) {}
