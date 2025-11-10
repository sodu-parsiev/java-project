package com.octomobi.backendmarketing.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.octomobi.backendmarketing.command.CommandDataAssembler;
import com.octomobi.backendmarketing.dto.FeedbackEvent;
import com.octomobi.backendmarketing.model.CampaignEntity;
import com.octomobi.backendmarketing.model.CampaignStatus;
import com.octomobi.backendmarketing.repository.CampaignRepository;
import com.octomobi.backendmarketing.service.campaign.CampaignProcessor;
import com.octomobi.backendmarketing.service.campaign.CampaignProcessorFactory;
import com.octomobi.backendmarketing.service.session.MarketingCampaignFactory;
import jakarta.annotation.PostConstruct;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.octomobi.backendmarketing.model.CampaignStatus.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CampaignService {
    private final CampaignRepository campaignRepository;
    //    private final ConcurrentHashMap<Long, CampaignProcessorOld> activeCampaigns = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, CampaignProcessor> activeCampaigns = new ConcurrentHashMap<>();
    private final MarketingCampaignFactory marketingCampaignFactory;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final AtomicBoolean isAllInitialized = new AtomicBoolean(false);
    private final CampaignProcessorFactory campaignProcessorFactory;
    private final @NonNull CommandDataAssembler assembler;

    @Value("${app.restProcessingTopic}")
    private String FEEDBACK_QUEUE;

    @Value("${spring.jpa.properties.hibernate.jdbc.batch_size}")
    private int BATCH_SIZE;

    /*
    If was extreme stop of application - at first start all stuck campaigns move to EMERGENCY PAUSE
    */
    @PostConstruct
    public void init() {
        try {
            log.info("CHECKING STUCK CAMPAIGNS...");
            int runningUpdated = campaignRepository.updateStatusForStuckCampaigns(RUNNING, EMERGENCY_PAUSED);
            log.info("MOVED {} STUCK CAMPAIGNS TO EMERGENCY_PAUSED", runningUpdated);

            restore();

            int finishedUpdated = campaignRepository.updateStatusForStuckCampaigns(FINISHED, FINISHING);
            log.info("MOVED {} STUCK CAMPAIGNS FROM FINISHED TO FINISHING", finishedUpdated);

            campaignRepository.updateStatusByCid(0, SCHEDULED);
            log.info("MOVED SANDBOX CAMPAIGNS TO SCHEDULED");
        } catch (Exception e) {
            log.error("INIT ERROR: {}", e.getMessage(), e);
        } finally {
            isAllInitialized.set(true);
        }
    }

    private void restore() {
        //TODO not implemented yet
    }

    @Scheduled(fixedRate = 60_000, initialDelay = 15_000)
    public void check() {
        log.info("CHECKING CAMPAIGNS TO RUN...");

        if (!isAllInitialized.get()) {
            log.warn("INIT NOT FINISHED...SKIPPING CHECK...");
            return;
        }

        List<CampaignEntity> campaignEntities = campaignRepository.getCampaignList();
        log.info("FOUND {} CAMPAIGNS", campaignEntities.size());

        for (CampaignEntity campaignEntity : campaignEntities) {
            int campaignId = Math.toIntExact(campaignEntity.getId());
            switch (campaignEntity.getStatus()) {
                case SCHEDULED -> runCampaign(campaignEntity);
                case AWAITING_PAUSE -> pauseCampaign(campaignId);
                case STOPPING -> stopCampaign(campaignId);
                case FINISHING -> finishCampaign(campaignEntity);
                case FINALIZING -> finalizeCampaign(campaignId);
            }
        }
        checkFeedbacks(); //TODO maybe in separate schedule
    }

    private void runCampaign(CampaignEntity campaignEntity) {
        int campaignId = Math.toIntExact(campaignEntity.getId());

        //TODO: insert tar here VVV
//        CampaignProcessorOld newProcessor = new CampaignProcessorOld(campaignEntity,
//                marketingCampaignFactory.create((int) campaignId, campaignEntity.getOutput(), campaignEntity.getTarType(), true), // in case of recovery or should be false
//                campaignRepository);

        CampaignProcessor newProcessor = campaignProcessorFactory.createProcessor(campaignEntity, true, assembler);

//        CampaignProcessorOld existing = activeCampaigns.putIfAbsent(campaignId, newProcessor);
        CampaignProcessor existing = activeCampaigns.putIfAbsent(campaignId, newProcessor);

        if (existing == null) {
            newProcessor.start(true);
            campaignRepository.updateStatusByCid(campaignId, RUNNING);
            log.info("STARTED CAMPAIGN {}", campaignId);
        } else if (existing.isPaused()) {
            existing.resume();
            campaignRepository.updateStatusByCid(campaignId, RUNNING);
            log.info("RESUMED CAMPAIGN {}", campaignId);
        } else {
            log.warn("CAMPAIGN {} ALREADY RUNNING...SKIPPED", campaignId);
        }
//        processor.start(true);
//        activeCampaigns.put(campaignEntity.getId(), processor);
//        campaignRepository.updateStatus(campaignEntity.getId(), RUNNING);
    }

    private void pauseCampaign(int campaignId) {
//        CampaignProcessorOld processor = activeCampaigns.get(campaignId);
        CampaignProcessor processor = activeCampaigns.get(campaignId);
        if (processor != null) {
            processor.pause();
        }
        campaignRepository.updateStatusByCid(campaignId, PAUSED);
        log.info("PAUSED CAMPAIGN {}", campaignId);
    }

    private void stopCampaign(int campaignId) {
        stopCampaignProcessor(campaignId, STOPPED);
    }

    private void finishCampaign(CampaignEntity campaignEntity) {
        int campaignId = Math.toIntExact(campaignEntity.getId());

        if (!activeCampaigns.containsKey(campaignId)) {//TODO not implemented yet
            //TODO: insert tar here VVV
//            CampaignProcessorOld processor = new CampaignProcessorOld(campaignEntity,
//                    marketingCampaignFactory.create(campaignId.intValue(), campaignEntity.getOutput(), campaignEntity.getTarType(), false), // in case of recovery or should be false
//                    campaignRepository);
            CampaignProcessor processor = campaignProcessorFactory.createProcessor(campaignEntity, false, assembler);
            processor.start(false);
            activeCampaigns.putIfAbsent(campaignId, processor);
        }
        campaignRepository.updateStatusByCid(campaignId, FINISHED);
        log.info("FINISHED CAMPAIGN {}", campaignId);
    }

    private void finalizeCampaign(int campaignId) {
        stopCampaignProcessor(campaignId, FINALIZED);
    }

    private void checkFeedbacks() {
        List<FeedbackEvent> feedbackList = new ArrayList<>();

        for (int i = 0; i < BATCH_SIZE; i++) {
            Message message = rabbitTemplate.receive(FEEDBACK_QUEUE, 100);
            if (message == null) {
                break;
            }

            String body = new String(message.getBody(), StandardCharsets.UTF_8);

            try {
                FeedbackEvent feedback = objectMapper.readValue(body, FeedbackEvent.class);
                feedbackList.add(feedback);
                log.info("GET NEW FEEDBACK {}", feedback);
            } catch (Exception e) {
                log.error("CAN'T PARSE MESSAGE: {} \n{}", body, e.getMessage(), e);
            }
        }

        if (!feedbackList.isEmpty()) {
            campaignRepository.batchInsertForFeedbacks(feedbackList);
            log.info("SAVED {} FEEDBACKS", feedbackList.size());
        }
    }

    private void stopCampaignProcessor(int campaignId, CampaignStatus status) {
        log.info("START {} CAMPAIGN [{}]", status.name(), campaignId);

        updateCampaignStats(campaignId);

        campaignRepository.deleteRedisStatistics(campaignId);
        log.info("CLEAN CAMPAIGN STATS [{}] IN REDIS", campaignId);

//        CampaignProcessorOld processor = activeCampaigns.remove(campaignId);
        CampaignProcessor processor = activeCampaigns.remove(campaignId);
        if (processor != null) {
            processor.stop();
        }
        campaignRepository.updateStatusByCid(campaignId, status);
    }

    //    public ConcurrentHashMap<Long, CampaignProcessorOld> getActiveCampaignList() {
    public ConcurrentHashMap<Integer, CampaignProcessor> getActiveCampaignList() {
        return activeCampaigns;
    }

    public void clearActiveCampaignList() {
        activeCampaigns.clear();
    }

    public void updateCampaignStats(int campaignId) {
        Map<Object, Object> statByCampaign = campaignRepository.getStatsInRedis(campaignId);
        if (!statByCampaign.isEmpty()) {
            log.info("FOUND CAMPAIGN STATS [{}] {}", campaignId, statByCampaign);
            int sentCount = Integer.parseInt(String.valueOf(statByCampaign.getOrDefault("sent", 0)));
            int deliveredCount = Integer.parseInt(String.valueOf(statByCampaign.getOrDefault("delivered", 0)));
            int feedbackCount = 0; // TODO can't track feedback count
            int failedRows = 0; // TODO not implemented yet

            campaignRepository.updateCampaignStatistic(campaignId, sentCount, deliveredCount, feedbackCount, failedRows);
            log.info("UPDATED CAMPAIGN STATS [{}]", campaignId);
        } else {
            log.warn("CAMPAIGN STATS [{}] IS EMPTY", campaignId);
        }
    }
}