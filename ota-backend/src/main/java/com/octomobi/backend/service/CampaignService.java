package com.octomobi.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.octomobi.backend.model.CampaignEntity;
import com.octomobi.backend.model.CampaignStatus;
import com.octomobi.backend.repository.CampaignRepository;
import com.octomobi.backend.service.session.CampaignFactory;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.octomobi.backend.model.CampaignStatus.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CampaignService {
    private final CampaignRepository campaignRepository;
    private final ConcurrentHashMap<Long, CampaignProcessor> activeCampaigns = new ConcurrentHashMap<>();
    private final CampaignFactory campaignFactory;
    private final ObjectMapper objectMapper;

    @Value("${app.pauseTimeout}")
    private long pauseTimeout;

    /*
    If was extreme stop of application - at first start all stuck campaigns move to EMERGENCY PAUSE
    */
    @PostConstruct
    public void init() {
        try {
            log.info("Let's check stuck campaigns...");
            int updated = campaignRepository.updateStatusForStuckCampaigns(RUN, EMERGENCY_SUSPEND);
            log.info("Moved {} stuck campaigns to EMERGENCY_PAUSE", updated);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }

    //TODO think about separate STOP and FINISH as like in marketing
    @Scheduled(fixedRate = 30_000, initialDelay = 10_000)
    public void checkCampaigns() {
        log.info("Checking campaigns...");
        List<CampaignEntity> campaignEntities = campaignRepository.findAll();
        log.info("Found {} campaignEntities", campaignEntities.size());
        for (CampaignEntity campaignEntity : campaignEntities) {
            switch (campaignEntity.getStatus()) {
                case START -> startCampaign(campaignEntity);
                case PAUSE -> pauseCampaign(campaignEntity.getId());
                case STOP -> stopCampaign(campaignEntity.getId());
                case FINISH -> finishCampaign(campaignEntity.getId());
            }
        }
    }

    private void startCampaign(CampaignEntity campaignEntity) {
        if (activeCampaigns.containsKey(campaignEntity.getId())) {
            log.warn("Campaign {} already has a running processor. Skipping start.", campaignEntity.getId());
            return;
        }

        CampaignProcessor processor = new CampaignProcessor(campaignEntity
                , campaignFactory.create(campaignEntity.getId().intValue())
                , campaignRepository, objectMapper);
        processor.start();
        activeCampaigns.put(campaignEntity.getId(), processor);
        campaignRepository.updateStatus(campaignEntity.getId(), RUN);
    }

    private void pauseCampaign(Long campaignId) {
        stop(campaignId, SUSPEND);
    }

    private void stopCampaign(Long campaignId) {
        Map<Object, Object> stats = campaignRepository.getStats(campaignId);
        if (!stats.isEmpty()) {//TODO here need separate to STOP and FINISH
            int processedRows = (int) stats.getOrDefault("delivered", 0);
            int failedRows = (int) stats.getOrDefault("failed", 0);
            campaignRepository.updateCampaignStatistic(campaignId, processedRows, failedRows);
        } else {
            log.error("Campaign {} stats is empty", campaignId);
        }
        campaignRepository.deleteCampaignStatistics(campaignId);
        stop(campaignId, TERMINATED);
    }

    private void finishCampaign(Long campaignId) {
        stop(campaignId, FINISHED);
    }

    private void stop(Long campaignId, CampaignStatus status) {
        CampaignProcessor processor = activeCampaigns.remove(campaignId);
        if (processor != null) {
            processor.stop();
        }
        campaignRepository.updateStatus(campaignId, status);
    }

    public CampaignProcessor getProcessor(Long campaignId) {
        return activeCampaigns.get(campaignId);
    }

    @PreDestroy
    public void shutdown() {
        log.info("Shutting down CampaignService...");

        // Send stop to all campaigns
        for (Long campaignId : activeCampaigns.keySet()) {
            stop(campaignId, EMERGENCY_SUSPEND);
        }

        // Wait threads will stop
        activeCampaigns.values().forEach(processor -> {
            try {
                processor.awaitTermination();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // Clear "activeCampaigns"
        activeCampaigns.clear();

        log.info("CampaignService shutdown complete.");
    }
}