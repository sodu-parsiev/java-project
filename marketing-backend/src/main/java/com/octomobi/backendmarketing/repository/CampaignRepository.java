package com.octomobi.backendmarketing.repository;

import com.octomobi.backendmarketing.dto.*;
import com.octomobi.backendmarketing.model.CampaignEntity;
import com.octomobi.backendmarketing.model.CampaignStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Slf4j
@Repository
@RequiredArgsConstructor
public class CampaignRepository {
    @PersistenceContext
    private EntityManager entityManager;

    private final RedisTemplate<String, Object> redisTemplate;
    private final JdbcTemplate jdbcTemplate;

    @Value("${spring.data.redis.campaignKey}")
    private String REDIS_CAMPAIGN_KEY;

    @Value("${spring.data.redis.memberKey}")
    private String REDIS_MEMBER_KEY;

    @Transactional
    public List<CampaignEntity> getCampaignList() {
        String query = """
                SELECT c.id, c.name, c.status, c.output, c.speed
                , IFNULL(c.total_count,0) total_count
                , IFNULL(c.processed_count ,0) processed_count
                , IFNULL(c.sent_count ,0) sent_count
                , IFNULL(c.delivered_count,0) delivered_count
                , IFNULL(c.feedback_count,0) feedback_count
                , IFNULL(c.failed_count,0) failed_count
                , c.created_at, c.updated_at, c.campaign_type
                , (
                    SELECT GROUP_CONCAT(u.incoming_queue ORDER BY u.session_id SEPARATOR ',')
                        FROM short_code_sessions u
                        WHERE u.short_code_id = c.short_code_id
                        ) AS queues
                    , sc.code short_code, tt.code tar_type
                FROM campaigns c
                LEFT JOIN short_codes sc on sc.id = c.short_code_id
                LEFT JOIN tar_types tt on tt.id = c.tar_type_id
                WHERE c.status IN ('SCHEDULED','AWAITING_PAUSE','STOPPING','FINISHING','FINALIZING')
                AND c.start_date <= now()
                """;

        return entityManager.createNativeQuery(query, CampaignEntity.class).getResultList();
    }

    @Transactional
    public void updateStatusByCid(int campaignId, CampaignStatus status) {
        String query = """
                UPDATE campaigns SET status=:status, updated_at = now()
                WHERE id = :campaignId
                """;

        entityManager.createNativeQuery(query)
                .setParameter("status", status.name())
                .setParameter("campaignId", campaignId)
                .executeUpdate();
    }

    @Transactional
    public int updateStatusForStuckCampaigns(CampaignStatus oldStatus, CampaignStatus newStatus) {
        String query = """
                UPDATE campaigns SET status=:newStatus, updated_at = now()
                WHERE status = :oldStatus
                """;

        return entityManager.createNativeQuery(query)
                .setParameter("newStatus", newStatus.name())
                .setParameter("oldStatus", oldStatus.name())
                .executeUpdate();
    }

    // STANDARD CAMPAIGNS
    @Transactional
    public List<StandardMsisdnDto> getStandardListByCid(long campaignId, Long lastId, int batchSize) {
        String query = """
                SELECT cm.id as id, cm.campaign_id, cm.msisdn, NULL as variables
                FROM campaign_msisdns cm
                WHERE cm.id > :lastId 
                  AND cm.campaign_id = :campaignId 
                  AND cm.delivery_status IS NULL
                ORDER BY cm.id ASC
                LIMIT :batchSize
                """;
        List<Object[]> results = entityManager.createNativeQuery(query)
                .setParameter("lastId", lastId)
                .setParameter("campaignId", campaignId)
                .setParameter("batchSize", batchSize)
                .getResultList();

        return results.stream()
                .map(r -> new StandardMsisdnDto(
                        ((Number) r[0]).longValue(), // id
                        campaignId, // campaign_id
                        (String) r[2],  // msisdn
                        (String) r[3]
                ))
                .toList();
    }

    public void updateDeliveryStatusStandard(List<DeliveryEvent> batch) {
        //Important! If batch size more than 1k rows - you need set batch size manually in code
        String sql = """
                    UPDATE campaign_msisdns
                    SET sent_at = ?, 
                        delivered_at = ?, 
                        delivery_status = ?, 
                        updated_at = NOW()
                    WHERE campaign_id = ? AND msisdn = ?
                """;

        jdbcTemplate.batchUpdate(sql, new BatchPreparedStatementSetter() {

            @Override
            public void setValues(PreparedStatement ps, int i) throws SQLException {
                DeliveryEvent event = batch.get(i);
                ps.setTimestamp(1, Timestamp.valueOf(event.getPushSentDateTime()));
                ps.setTimestamp(2, Timestamp.valueOf(event.getReceivedDateTime()));
                ps.setString(3, event.getDeliveryStatus());
                ps.setLong(4, event.getCampaignId());
                ps.setString(5, event.getMsisdn());
            }

            @Override
            public int getBatchSize() {
                log.info("updateDeliveryStatusStandard: {}", batch.size());
                return batch.size();
            }
        });
    }

    // TRIGGERED CAMPAIGNS
    @Transactional
    public List<TriggeredMsisdnDto> getTriggeredListByCid(long campaignId, Long lastId, int batchSize) {
        String query = """
                SELECT cm.id, cm.campaign_id, cm.msisdn, er.variables, tt.code as tar_type, c.output as template,
                (
                    SELECT GROUP_CONCAT(u.incoming_queue ORDER BY u.session_id SEPARATOR ',')
                    FROM short_code_sessions u
                    WHERE u.short_code_id = c.short_code_id
                ) AS queues, 
                sc.code short_code
                FROM trigger_msisdn cm
                LEFT JOIN external_requests er ON er.id = cm.request_id
                LEFT JOIN campaigns c ON c.id = cm.campaign_id
                LEFT JOIN tar_types tt on tt.id = c.tar_type_id
                LEFT JOIN short_codes sc on sc.id = c.short_code_id
                WHERE cm.campaign_id > 0
                  AND cm.id > :lastId
                  AND cm.delivery_status IS NULL
                ORDER BY cm.id ASC
                LIMIT :batchSize
                """;
        List<Object[]> results = entityManager.createNativeQuery(query)
                .setParameter("lastId", lastId)
                .setParameter("batchSize", batchSize)
                .getResultList();

        return results.stream()
                .map(r -> new TriggeredMsisdnDto(
                        ((Number) r[0]).longValue(), // id
                        campaignId, // campaign_id
                        (String) r[2], // msisdn
                        (String) r[3], // variables
                        (String) r[4], // tar_type
                        (String) r[5], // template
                        (String) r[6], // queues
                        (String) r[7]  // short_code
                ))
                .toList();
    }

    @Transactional
    public List<SandboxMsisdnDto> getSandboxListByCid(long campaignId, Long lastId, int batchSize) {
        String query = """
                SELECT cm.id as id, cm.campaign_id, cm.msisdn, er.variables, tt.code as tarType, c.output as template,
                (
                    SELECT GROUP_CONCAT(u.incoming_queue ORDER BY u.session_id SEPARATOR ',')
                    FROM short_code_sessions u
                    WHERE u.short_code_id = c.short_code_id
                ) AS queues, 
                sc.code short_code
                FROM trigger_msisdn cm
                LEFT JOIN external_requests er ON er.id = cm.request_id
                LEFT JOIN campaigns c ON c.id = er.campaign_id
                LEFT JOIN tar_types tt on tt.id = c.tar_type_id
                LEFT JOIN short_codes sc on sc.id = c.short_code_id
                WHERE cm.id > :lastId
                  AND cm.campaign_id = :campaignId
                  AND cm.delivery_status IS NULL
                ORDER BY cm.id ASC
                LIMIT :batchSize
                """;
        List<Object[]> results = entityManager.createNativeQuery(query)
                .setParameter("lastId", lastId)
                .setParameter("campaignId", campaignId)
                .setParameter("batchSize", batchSize)
                .getResultList();

        return results.stream()
                .map(r -> new SandboxMsisdnDto(
                        ((Number) r[0]).longValue(), // id
                        campaignId, // campaign_id
                        (String) r[2], // msisdn
                        (String) r[3], // variables
                        (String) r[4], // tarType
                        (String) r[5], // template
                        (String) r[6], // queues
                        (String) r[7]  // short_code
                ))
                .toList();
    }

    public void updateDeliveryStatusTrigger(List<DeliveryEvent> batch) {
        //Important! If batch size more than 1k rows - you need set batch size manually in code
        String sql = """
                    UPDATE trigger_msisdn
                    SET sent_at = ?, 
                        delivered_at = ?, 
                        delivery_status = ?, 
                        updated_at = NOW()
                    WHERE campaign_id = ? 
                      AND msisdn = ?
                      AND delivery_status IS NULL 
                      AND created_at >= NOW() - INTERVAL 25 HOUR;
                """;

        jdbcTemplate.batchUpdate(sql, new BatchPreparedStatementSetter() {

            @Override
            public void setValues(PreparedStatement ps, int i) throws SQLException {
                DeliveryEvent event = batch.get(i);
                ps.setTimestamp(1, Timestamp.valueOf(event.getPushSentDateTime()));
                ps.setTimestamp(2, Timestamp.valueOf(event.getReceivedDateTime()));
                ps.setString(3, event.getDeliveryStatus());
                ps.setLong(4, event.getCampaignId());
                ps.setString(5, event.getMsisdn());
            }

            @Override
            public int getBatchSize() {
                log.info("updateDeliveryStatusTrigger: {}", batch.size());
                return batch.size();
            }
        });
    }

    // Redis
    public void startCampaign(int campaignId) {
        String key = getRedisCampaignKey(campaignId);
        redisTemplate.opsForHash().put(key, "sent", 0);
        redisTemplate.opsForHash().put(key, "delivered", 0);
        redisTemplate.opsForHash().put(key, "feedback", 0);
        redisTemplate.opsForHash().put(key, "lastId", 0);
        redisTemplate.opsForSet().add(REDIS_MEMBER_KEY, String.valueOf(campaignId));
    }

    public void updateRedisStatisticsBySentAndLastId(int campaignId, long sentCount, long lastId) {
        String key = getRedisCampaignKey(campaignId);
        redisTemplate.opsForHash().put(key, "sent", sentCount);
        redisTemplate.opsForHash().put(key, "lastId", lastId);
    }

    public void updateRedisStatisticsByDelivered(int campaignId, Long delivered) {
        String key = getRedisCampaignKey(campaignId);
        redisTemplate.opsForHash().increment(key, "delivered", delivered);
    }

    public Map<Object, Object> getStatsInRedis(int campaignId) {
        String key = getRedisCampaignKey(campaignId);
        try {
            return redisTemplate.opsForHash().entries(key);
        } catch (Exception e) {
            log.error("GET_STATS_IN_REDIS [{}]: READ ERROR {}", campaignId, e.getMessage(), e);
            return Collections.emptyMap();
        }
    }

    public void deleteRedisStatistics(int campaignId) {
        String key = getRedisCampaignKey(campaignId);
        redisTemplate.delete(key);
        redisTemplate.opsForSet().remove(REDIS_MEMBER_KEY, String.valueOf(campaignId));
    }

    private String getRedisCampaignKey(int campaignId) {
        return REDIS_CAMPAIGN_KEY + ":" + campaignId;
    }

    @Transactional
    public void updateCampaignStatistic(int campaignId, int sentCount, int deliveredCount, int feedbackCount, int failedCount) {
        String query = """
                UPDATE campaigns 
                SET sent_count = :sentCount, 
                    delivered_count = :deliveredCount, 
                    feedback_count = :feedbackCount, 
                    failed_count = :failedCount, updated_at = now()
                WHERE id = :campaignId
                """;

        entityManager.createNativeQuery(query)
                .setParameter("campaignId", campaignId)
                .setParameter("sentCount", sentCount)
                .setParameter("deliveredCount", deliveredCount)
                .setParameter("feedbackCount", feedbackCount)
                .setParameter("failedCount", failedCount)
                .executeUpdate();
    }

    @Transactional
    public void batchInsertForFeedbacks(List<FeedbackEvent> feedbackList) {
        String insertQuery = "INSERT IGNORE INTO campaign_feedbacks (campaign_id, msisdn, feedback, created_at) VALUES (?, ?, ?, NOW())";

        try {
            jdbcTemplate.batchUpdate(insertQuery, new BatchPreparedStatementSetter() {
                @Override
                public void setValues(PreparedStatement ps, int i) throws SQLException {
                    FeedbackEvent feedback = feedbackList.get(i);
                    ps.setLong(1, feedback.getCampaignId());
                    ps.setString(2, feedback.getMsisdn());
                    ps.setString(3, String.valueOf(feedback.getFeedbackId()));
                }

                @Override
                public int getBatchSize() {
                    return feedbackList.size();
                }
            });
        } catch (DataAccessException e) {
            log.error("Error batch insert: ", e);

            // If batch insert error than one by one
            for (FeedbackEvent feedback : feedbackList) {
                try {
                    jdbcTemplate.update(insertQuery, feedback.getCampaignId(), feedback.getMsisdn(), String.valueOf(feedback.getFeedbackId()));
                } catch (DataAccessException singleEx) {
                    log.error("Error row insert: {}", feedback.getMsisdn(), singleEx);
                }
            }
        }

//        List<FeedbackCount> feedbackCountList = feedbackList.stream()
//                .collect(Collectors.groupingBy(
//                        FeedbackEvent::getCampaignId,
//                        Collectors.counting()
//                ))
//                .entrySet().stream()
//                .map(entry -> new FeedbackCount(entry.getKey(), entry.getValue()))
//                .toList();
//
//        for (FeedbackCount fc : feedbackCountList) {
//            String key = getRedisCampaignKey(fc.campaignId());
//            redisTemplate.opsForHash().increment(key, "feedback", fc.feedbackCount());
//        }
    }


}