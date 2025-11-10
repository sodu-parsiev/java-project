package com.octomobi.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;


@ConfigurationProperties(prefix = "app")
public record AppProperties(
        int sessionPoolThreadCount,
        int internalBufferSize,
        int sessionTtlSec,
        String sendTopic,
        String receiveTopic
) {
}
