package com.octomobi.backend.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.octomobi.backend.dto.CommandDto;
import com.octomobi.backend.dto.MsisdnQueryDto;
import com.octomobi.backend.model.AppletEntity;
import com.octomobi.backend.model.CampaignEntity;
import com.octomobi.backend.model.CampaignStatus;
import com.octomobi.backend.service.session.SessionResultData;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;

import static org.springframework.util.StringUtils.hasText;

@Slf4j
@Repository
@RequiredArgsConstructor
public class CampaignRepository {
    @PersistenceContext
    private EntityManager entityManager;

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;

    private static final int BATCH_SIZE = 5000;

    @Transactional
    public List<CampaignEntity> findAll() {
        String query = """
                SELECT c.id, c.name, c.status, c.output
                     , IFNULL(c.total_rows,0) total_rows
                     , IFNULL(c.processed_rows,0) processed_rows
                     , IFNULL(c.failed_rows,0) failed_rows
                     , c.created_at, c.updated_at, c.applet_id
                     , (
                        SELECT GROUP_CONCAT(u.incoming_queue ORDER BY u.session_id SEPARATOR ',')
                        FROM short_code_sessions u
                        WHERE u.short_code_id = c.short_code_id
                        ) AS queues
                    , sc.code short_code
                FROM campaigns c
                LEFT JOIN short_codes sc on sc.id = c.short_code_id
                WHERE c.status IN ('START','PAUSE','STOP','FINISH')
                AND c.start_date <= now()
                """;

        return entityManager.createNativeQuery(query, CampaignEntity.class).getResultList();
    }

    @Transactional
    public void updateStatus(Long campaignId, CampaignStatus status) {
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

    @Transactional
    public void updateCampaignStatistic(Long campaignId, int processedRows, int failedRows) {
        String query = """
                UPDATE campaigns SET processed_rows=:processedRows, failed_rows =:failedRows, updated_at = now()
                WHERE id = :campaignId
                """;

        entityManager.createNativeQuery(query)
                .setParameter("processedRows", processedRows)
                .setParameter("failedRows", failedRows)
                .setParameter("campaignId", campaignId)
                .executeUpdate();
    }

    @Transactional
    public List<CommandDto> getCommandListByCampaignId(Long campaignId) {
        String query = """
                SELECT cc.order_by as id, c.name AS command, c.instruction
                FROM campaign_commands cc
                JOIN commands c ON cc.command_id = c.id
                WHERE cc.campaign_id = :campaignId
                ORDER BY cc.order_by
                """;

        return entityManager.createNativeQuery(query, CommandDto.class)
                .setParameter("campaignId", campaignId)
                .getResultList();
    }

    @Transactional
    public AppletEntity getAppletById(Long appletId) {
        String query = """
                SELECT id, aid, name, instruction, description, created_at, updated_at, created_by
                FROM applets
                WHERE id=:appletId
                """;

        Object[] result = (Object[]) entityManager.createNativeQuery(query)
                .setParameter("appletId", appletId)
                .getSingleResult();

        return new AppletEntity(
                ((Number) result[0]).longValue(), // id
                (String) result[1], // aid
                (String) result[2], // name
                (String) result[3], // description
                (String) result[4], // instruction
                ((Timestamp) result[5]).toLocalDateTime(), // created_at
                ((Timestamp) result[6]).toLocalDateTime(), // updated_at
                ((Number) result[7]).longValue()  // created_by
        );
    }

    @Transactional
    public List<MsisdnQueryDto> getMsisdnListByCampaignId(long campaignId, Long lastId, int batchSize) {
        String query = """
                SELECT cm.merge_id as id, cm.campaign_id, cm.msisdn, md.kic, md.kid, md.iccid, a.aid, md.counter
                FROM campaign_msisdns cm
                LEFT JOIN merged_data md ON md.id = cm.merge_id
                LEFT JOIN campaigns c ON c.id = cm.campaign_id
                LEFT JOIN applets a ON a.id = c.applet_id
                WHERE cm.merge_id > :lastId AND cm.campaign_id = :campaignId
                AND cm.status = 'NEW'
                ORDER BY cm.merge_id ASC
                LIMIT :batchSize
                """;
        List<Object[]> results = entityManager.createNativeQuery(query)
                .setParameter("lastId", lastId)
                .setParameter("campaignId", campaignId)
                .setParameter("batchSize", batchSize)
                .getResultList();

        return results.stream()
                .map(r -> new MsisdnQueryDto(
                        ((Number) r[0]).longValue(), // id
                        campaignId, // campaign_id
                        (String) r[2],  // msisdn
                        (String) r[3],  // kic
                        (String) r[4],  // kid
                        (String) r[5],  // iccid
                        (String) r[6],   // aid
                        (Integer) r[7]  // counter
                ))
                .toList();
    }

    @Transactional
    public void updateBatch(List<SessionResultData> batch) {
        String query = "UPDATE campaign_msisdns SET status = ?, updated_at = NOW() WHERE msisdn = ? AND campaign_id = ?";

        for (int i = 0; i < batch.size(); i++) {
            SessionResultData result = batch.get(i);
            entityManager.createNativeQuery(query)
                    .setParameter(1, result.state().name())
                    .setParameter(2, result.msisdn())
                    .setParameter(3, result.campaignId())
                    .executeUpdate();
            if (i % BATCH_SIZE == 0) {
                entityManager.flush();
                entityManager.clear();
            }
        }
        entityManager.flush();
        entityManager.clear();
    }

    public Long getLastId(long campaignId) {
        String lastMsisdn = null;

        try {
            String msisdnQuery = """
            SELECT msisdn FROM campaign_results
            WHERE campaign_id = ?
            ORDER BY id DESC LIMIT 1
            """;
            lastMsisdn = jdbcTemplate.queryForObject(msisdnQuery, String.class, campaignId);
        } catch (Exception e) {
            log.error("getLastId msisdnQuery: {}", e.getMessage(), e);
        }

        if (!hasText(lastMsisdn)) {
            return 0L; //If no data then return 0
        }

        String idQuery = "SELECT id FROM merged_data WHERE msisdn = ? LIMIT 1";
        try {
            return jdbcTemplate.queryForObject(idQuery, new IdRowMapper(), lastMsisdn);
        } catch (Exception e) {
            log.error("getLastId idQuery: {}", e.getMessage(), e);
            return 0L; //If no data then return 0
        }
    }

    static class IdRowMapper implements RowMapper<Long> {
        @Override
        public Long mapRow(ResultSet rs, int rowNum) throws SQLException {
            return rs.getLong("id");
        }
    }

    @Transactional
    public void updateBatch2(List<SessionResultData> batch) {
        String insertQuery = "INSERT IGNORE INTO campaign_results (campaign_id, msisdn, counter, status, created_at) VALUES (?, ?, ?, ?, NOW())";
        String updateQuery = "UPDATE merged_data SET counter = ? WHERE msisdn_id = ?";

        try {
            jdbcTemplate.batchUpdate(insertQuery, new BatchPreparedStatementSetter() {
                @Override
                public void setValues(PreparedStatement ps, int i) throws SQLException {
                    SessionResultData result = batch.get(i);
                    ps.setLong(1, result.campaignId());
                    ps.setString(2, result.msisdn());
                    ps.setLong(3, result.expectedCntr());
                    ps.setString(4, result.state().name());
                }

                @Override
                public int getBatchSize() {
                    return batch.size();
                }
            });

            jdbcTemplate.batchUpdate(updateQuery, new BatchPreparedStatementSetter() {
                @Override
                public void setValues(PreparedStatement ps, int i) throws SQLException {
                    SessionResultData result = batch.get(i);
                    ps.setLong(1, result.expectedCntr());
                    ps.setString(2, result.msisdn());
                }

                @Override
                public int getBatchSize() {
                    return batch.size();
                }
            });
        } catch (DataAccessException e) {
            log.error("Error batch insert: ", e);

            // При ошибке выполняем поэлементную вставку
            for (SessionResultData result : batch) {
                try {
                    jdbcTemplate.update(insertQuery, result.msisdn(), result.campaignId(), result.state().name());
                } catch (DataAccessException singleEx) {
                    log.error("Error row insert: {}", result.msisdn(), singleEx);
                }

                try {
                    jdbcTemplate.update(updateQuery, result.expectedCntr(), result.msisdn());
                } catch (DataAccessException updateEx) {
                    log.error("Error updating merged_data for msisdn: {}", result.msisdn(), updateEx);
                }
            }
        }

    }

    public void startCampaign(Long campaignId, Long totalNumbers) {
        String key = "campaign_stats:" + campaignId;
        redisTemplate.opsForHash().put(key, "total_sent", totalNumbers);
        redisTemplate.opsForHash().put(key, "processed", 0);
        redisTemplate.opsForHash().put(key, "delivered", 0);
        redisTemplate.opsForHash().put(key, "failed", 0);
        redisTemplate.opsForSet().add("active_campaigns", campaignId.toString()); //TODO move to variable in prop file and change to count here and in table Think about remove campaign_result table
    }

    public void updateCampaignStatisticsByDeliveredAndFailed(Long campaignId, Long delivered, Long failed) {
        String key = "campaign_stats:" + campaignId;
        redisTemplate.opsForHash().increment(key, "delivered", delivered);
        redisTemplate.opsForHash().increment(key, "failed", failed);
    }

    public void updateCampaignStatisticsByProcessed(Long campaignId, Long processed) {
        String key = "campaign_stats:" + campaignId;
        redisTemplate.opsForHash().increment(key, "processed", processed);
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
