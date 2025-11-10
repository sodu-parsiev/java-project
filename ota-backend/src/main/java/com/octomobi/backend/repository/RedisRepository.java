package com.octomobi.backend.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.util.Map;

@Repository
@RequiredArgsConstructor
public class RedisRepository {
    private final RedisTemplate<String, Object> redisTemplate;

    public void startCampaign(Long campaignId, Long totalNumbers) {
        String key = "campaign_stats:" + campaignId;
        redisTemplate.opsForHash().put(key, "total_sent", totalNumbers);
        redisTemplate.opsForHash().put(key, "delivered", 0);
        redisTemplate.opsForHash().put(key, "failed", 0);
        redisTemplate.opsForSet().add("active_campaigns", campaignId.toString());
    }

    public void updateCampaignStatistics(Long campaignId, Long delivered, Long failed) {
        String key = "campaign_stats:" + campaignId;
        redisTemplate.opsForHash().increment(key, "delivered", delivered);
        redisTemplate.opsForHash().increment(key, "failed", failed);
    }

    public Map<Object, Object> getStats(Long campaignId) {
        String key = "campaign_stats:" + campaignId;
        return redisTemplate.opsForHash().entries(key);
    }

    public void deleteCampaignStatistics(Long campaignId) {
        String key = "campaign_stats:" + campaignId;
        redisTemplate.delete(key);
        redisTemplate.opsForSet().remove("active_campaigns", campaignId.toString());
    }
}
