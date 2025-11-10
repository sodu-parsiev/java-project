package com.octomobi.backendmarketing.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        int sessionPoolThreadCount,
        int internalBufferSize,
        String sendTopic,
        String restProcessingTopic,
        String receiveTopic,
        int pushCacheTtlInHours
) {
}
