package com.octomobi.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.octomobi.backend.dto.CommandDto;
import com.octomobi.backend.dto.MsisdnQueryDto;
import com.octomobi.backend.model.CampaignEntity;
import com.octomobi.backend.model.CampaignStatus;
import com.octomobi.backend.repository.CampaignRepository;
import com.octomobi.backend.service.crypt.ScpAttributes;
import com.octomobi.backend.service.session.Campaign;
import com.octomobi.backend.service.session.SessionResultData;
import com.octomobi.backend.service.session.SessionState;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
public class CampaignProcessor {
    private final CampaignEntity campaignEntity;
    private final CampaignRepository campaignRepository;
    private final BlockingQueue<SessionResultData> processedDataQueue = new LinkedBlockingQueue<>();
    private final AtomicBoolean running = new AtomicBoolean(true);

    private final ExecutorService executorService = Executors.newFixedThreadPool(2);
    private final Campaign campaign;
    private final ObjectMapper objectMapper;

    private final static int allowedRunningSessionCount = 300;

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final List<CommandDto> instructionList;

    private final AtomicLong lastId = new AtomicLong(0L);
    private final AtomicLong deliveredCount = new AtomicLong(0);
    private final AtomicLong failedCount = new AtomicLong(0);
    private long processedCount = 0;
    private final long campaignId;

    public CampaignProcessor(CampaignEntity campaignEntity, Campaign campaign
            , CampaignRepository campaignRepository, ObjectMapper objectMapper) {
        this.campaignEntity = campaignEntity;
        this.campaignRepository = campaignRepository;
        this.campaign = campaign;
        this.objectMapper = objectMapper;
        this.instructionList = parseInstructions(campaignEntity.getOutput());
        this.campaignId = campaignEntity.getId();
    }

    public void start() {
        executorService.submit(() -> {
            Thread.currentThread().setName("CampaignProcessor-" + campaignId);
            processQueue();
        });

        executorService.submit(() -> {
            Thread.currentThread().setName("CampaignFetcher-" + campaignId);
            fetchAndProcessBatch();
        });

        scheduler.scheduleWithFixedDelay(() -> {
            Future<?> future = executorService.submit(this::checkDrain);
            try {
                future.get(10, TimeUnit.SECONDS);
            } catch (TimeoutException e) {
                log.warn("checkDrain execution exceeded time limit");
                future.cancel(true);
            } catch (Exception e) {
                log.error("Error in checkDrain: {}", e.getMessage(), e);
            }
        }, 1, 1, TimeUnit.MINUTES);

        campaignRepository.startCampaign(campaignId, campaignEntity.getTotalRows());
    }

    private void processQueue() {
        while (running.get() || !processedDataQueue.isEmpty()) {
            if (Thread.currentThread().isInterrupted()) break;
            try {
                List<SessionResultData> batch = new ArrayList<>();
                processedDataQueue.drainTo(batch, 1000);
                if (!batch.isEmpty()) {
                    log.info("Batch processed: {}", batch);
                    updateDatabase(batch);
                }
            } catch (Exception e) {
                log.error("Error in processQueue: {}", e.getMessage(), e);
            }
        }
    }

    private void fetchAndProcessBatch() {
        while (running.get() && !Thread.currentThread().isInterrupted()) {
            try {

                log.info("RUNNING SESSION COUNT {}", campaign.runningSessionCount());
                if (processedCount >= campaignEntity.getTotalRows() && campaign.runningSessionCount() <= 0) {
                    checkDrain();
                    TimeUnit.SECONDS.sleep(10);
                    log.info("All records processed, stopping fetchAndProcessBatch.");
                    campaignRepository.updateStatus(campaignId, CampaignStatus.FINISH);
                    break;
                }

                int batchSize = Math.max(allowedRunningSessionCount - campaign.runningSessionCount(), 0);
                if (batchSize > 0) {
                    if (lastId.get() == 0) {
                        lastId.set(campaignRepository.getLastId(campaignId));
                    }

                    List<MsisdnQueryDto> msisdnQueryDtoList = campaignRepository.getMsisdnListByCampaignId(campaignId, lastId.get(), batchSize);
                    log.info("Fetched {} MSISDNs for processing", msisdnQueryDtoList.size());

                    for (MsisdnQueryDto dto : msisdnQueryDtoList) {
                        try {
                            ScpAttributes scpAttributes = new ScpAttributes(
                                    (short) 0x1521,
                                    (byte) 0x05,
                                    HexFormat.of().parseHex(dto.getKic()),
                                    (byte) 0x00,
                                    null,
                                    0x00000000
                            );
                            log.info(dto.toString());

                            campaign.newSession(campaignEntity.getShortCode(), dto.getMsisdn(), dto.getCounter(), scpAttributes, instructionList, getRandomQueue(campaignEntity.getQueues()));
                            lastId.set(dto.getId());
                            processedCount++;
                            log.info("New session created with lastId = {}", lastId.get());
                        } catch (Exception e) {
                            log.error("Error creating session for DTO {}: {}", dto, e.getMessage(), e);
                        }
                        campaignRepository.updateCampaignStatisticsByProcessed(campaignId, processedCount); //TODO move to another place and change to sent
                    }

                }

                TimeUnit.SECONDS.sleep(5);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("Error in fetchAndProcessBatch: {}", e.getMessage(), e);
            }
        }
    }

    private void checkDrain() {
        try {
            List<SessionResultData> resultList = new ArrayList<>();
            campaign.drainSessionResultTo(resultList, allowedRunningSessionCount);
            processedDataQueue.addAll(resultList);
            log.info("Drained session count: {}", resultList.size());

            if (!resultList.isEmpty()) {
                long delivered = resultList.stream()
                        .filter(r -> r.state() == SessionState.FINISHED_OK)
                        .count();

                long failed = resultList.stream()
                        .filter(r -> r.state() != SessionState.FINISHED_OK && r.state() != SessionState.STARTED)
                        .count();

                long totalDelivered = deliveredCount.addAndGet(delivered);
                long totalFailed = failedCount.addAndGet(failed);

                campaignRepository.updateCampaignStatisticsByDeliveredAndFailed(campaignId, totalDelivered, totalFailed);
                log.info("Campaign {} stats updated: delivered = {}, failed = {}", campaignId, totalDelivered, totalFailed);
            }
        } catch (Exception e) {
            log.error("Error in checkDrain: {}", e.getMessage(), e);
        }
    }

    private void updateDatabase(List<SessionResultData> batch) {
        try {
            campaignRepository.updateBatch2(batch);
            log.info("Campaign {} updated with {} records", campaignId, batch.size());
        } catch (Exception e) {
            log.error("Failed to update database, retrying batch. Error: {}", e.getMessage(), e);
//            processedDataQueue.addAll(batch); // Maybe try later
        }
    }

    public void stop() {
        log.info("Stopping CampaignProcessor for campaign {}", campaignId);

        running.set(false);

        try {
            deliveredCount.set(0);
            failedCount.set(0);
            log.info("Deleted campaign statistics for {}", campaignId);
        } catch (Exception e) {
            log.error("Error deleting statistics for campaign {}: {}", campaignId, e.getMessage(), e);
        }

        try {
            while (!processedDataQueue.isEmpty()) {
                TimeUnit.SECONDS.sleep(1);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        campaign.close();
        scheduler.shutdownNow();
        executorService.shutdown();

        log.info("CampaignProcessor for campaign {} stopped.", campaignId);
    }

    public void awaitTermination() throws InterruptedException {
        if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
            executorService.shutdownNow();
        }

        if (!scheduler.awaitTermination(10, TimeUnit.SECONDS)) {
            scheduler.shutdownNow();
        }
    }

    private List<CommandDto> parseInstructions(String json) {
        if (json == null || json.isBlank()) {
            log.warn("CampaignEntity output is empty, returning empty instruction list");
            return Collections.emptyList();
        }

        try {
            JsonNode node = objectMapper.readTree(json);
            if (!node.isArray()) {
                log.error("Invalid JSON format: expected an array");
                return Collections.emptyList();
            }
            return objectMapper.convertValue(node, new TypeReference<>() {
            });
        } catch (Exception e) {
            log.error("Failed to parse instructions JSON: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    public static String getRandomQueue(String input) {
        String[] parts = input.split(",");
        if (parts.length == 0) return null;
        Random random = new Random();
        return parts[random.nextInt(parts.length)];
    }
}