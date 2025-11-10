package com.octomobi.backendmarketing.service.campaign;

import com.octomobi.backendmarketing.command.CommandDataAssembler;
import com.octomobi.backendmarketing.dto.DeliveryEvent;
import com.octomobi.backendmarketing.dto.StandardMsisdnDto;
import com.octomobi.backendmarketing.model.CampaignEntity;
import com.octomobi.backendmarketing.model.CampaignStatus;
import com.octomobi.backendmarketing.repository.CampaignRepository;
import com.octomobi.backendmarketing.service.session.MarketingCampaign;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static com.octomobi.backendmarketing.util.Utils.getRandomQueue;

@Slf4j
public class StandardCampaignProcessor extends AbstractCampaignProcessor {
    private final int processedCount;
    private final static int batchSize = 2_000;
    private final static int drainBatchSize = 1_000;

    private final AtomicLong lastId = new AtomicLong(0L);

    private final AtomicInteger deliveredCount = new AtomicInteger(0);
    private final AtomicInteger failedCount = new AtomicInteger(0);
    private final AtomicInteger sentCount = new AtomicInteger(0);

    private final AtomicBoolean isTimerStarted = new AtomicBoolean(false);
    private final AtomicBoolean isMarkAsDelivered = new AtomicBoolean(false);

    private static final int MAX_QUEUE_CAPACITY = 100_000;
    private final BlockingQueue<DeliveryEvent> processedDataQueue = new LinkedBlockingQueue<>(MAX_QUEUE_CAPACITY);

    private final static int ONE_MINUTE = 1;
    private final static int DAY_IN_MINUTES = 1450;

    private static List<String> hexSmsList = new ArrayList<>();

    public StandardCampaignProcessor(CampaignEntity campaignEntity,
                                     MarketingCampaign marketingCampaign,
                                     CampaignRepository campaignRepository,
                                     CommandDataAssembler assembler) {
        super(campaignEntity, marketingCampaign, campaignRepository, assembler);
        hexSmsList = assembler.createHexSmsList(campaignEntity.getOutput(), campaignId, campaignEntity.getTarType());
        this.processedCount = campaignEntity.getProcessedCount();
    }

    @Override
    public void start(boolean isNew) {
        log.info("CID STANDARD [{}] Starting STANDARD campaign...", campaignId);
        if (isNew) {
            campaignRepository.startCampaign(campaignId);
        } else {
            Map<Object, Object> statByCampaign = campaignRepository.getStatsInRedis(campaignId);
            if (statByCampaign.isEmpty()) {
                log.error("CID STANDARD [{}] RESTORE FAILED", campaignId);
                return;
            }

            sentCount.set((int) statByCampaign.getOrDefault("sent", 0));
            deliveredCount.set((int) statByCampaign.getOrDefault("delivered", 0));
        }

        executorService.submit(() -> {
            Thread.currentThread().setName("MarketingCampaignProcess-" + campaignId);
            processQueue();
        });

        //start fetch and send process
        executorService.submit(() -> {
            Thread.currentThread().setName("MarketingCampaignFetch-" + campaignId);
            fetchAndProcessBatch();
        });

        drainScheduler.scheduleWithFixedDelay(() -> {
            Future<?> future = executorService.submit(this::checkDrain);
            try {
                future.get(10, TimeUnit.SECONDS);
            } catch (TimeoutException e) {
                log.warn("checkDrain STANDARD execution exceeded time limit");
                future.cancel(true);
            } catch (Exception e) {
                log.error("Error in checkDrain: {}", e.getMessage(), e);
            }
        }, 1, 1, TimeUnit.MINUTES);
    }

    @SneakyThrows
    private void fetchAndProcessBatch() {
        while (running.get() && !Thread.currentThread().isInterrupted()) {
            try {
                boolean allDelivered = deliveredCount.get() >= processedCount;
                boolean allSent = sentCount.get() >= processedCount;

                log.info("CID STANDARD [{}] processedCount {}, sentCount {}, deliveredCount {}, isTimerStarted {}, isPaused {}, isMarkAsDelivered {}, allDelivered {}, allSent {}"
                        , campaignId, processedCount, sentCount.get(), deliveredCount.get(), isTimerStarted.get(), paused.get(), isMarkAsDelivered.get(), allDelivered, allSent);

                if (!isMarkAsDelivered.get() && allDelivered) {
                    isTimerStarted.set(false);
                    isMarkAsDelivered.set(true);
                }

                if (isTimerStarted.get()) {
                    log.info("CID STANDARD [{}] Skipping the iteration because shutdown timer is on", campaignId);
                    TimeUnit.SECONDS.sleep(60);
                    continue;
                }

                if (allDelivered) {
                    startShutdownTimer(ONE_MINUTE, false);
                    continue;
                } else if (allSent || paused.get()) {
                    startShutdownTimer(DAY_IN_MINUTES, true);
                    continue;
                }

                List<StandardMsisdnDto> msisdnList = campaignRepository.getStandardListByCid(campaignId, lastId.get(), batchSize);
                log.info("CID STANDARD [{}] FETCHED {} MSISDN ROWS", campaignId, msisdnList.size());

                for (StandardMsisdnDto dto : msisdnList) {
                    try {
                        log.info("CID STANDARD [{}] DTO: {}", campaignId, dto);
                        lastId.set(dto.getId());
                        marketingCampaign.sendPush(campaignEntity.getShortCode(), dto.getMsisdn(), getRandomQueue(campaignEntity.getQueues()), hexSmsList);
                    } catch (Exception e) {
                        log.error("CID STANDARD [{}] Error creating session for DTO {}: {}", campaignId, dto, e.getMessage(), e);
                    } finally {
                        long newCount = sentCount.incrementAndGet();
                        log.info("CID STANDARD [{}] LAST_ID {} SENT_COUNT {}", campaignId, lastId.get(), newCount);
                    }
                }

                campaignRepository.updateRedisStatisticsBySentAndLastId(campaignId, sentCount.get(), lastId.get());
                log.info("CID STANDARD [{}] UPDATED STATS sentCount {} lastId {}", campaignId, sentCount.get(), lastId.get());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("CID STANDARD [{}] FETCH AND PROCESS BATCH: {}", campaignId, e.getMessage(), e);
            }
            TimeUnit.SECONDS.sleep(10);
        }
    }

    @SneakyThrows
    private void startShutdownTimer(int minutesToWait, boolean isAllSent) {
        cancelShutdownTimer();
        shutdownTask = shutdownScheduler.schedule(this::finalizeCampaign, minutesToWait, TimeUnit.MINUTES);
        isTimerStarted.set(true);

        if (isAllSent) {
            finishCampaign();
        }

        log.info("CID STANDARD [{}] START SHUTDOWN TIMER IN {} MINUTES", campaignId, minutesToWait);
        TimeUnit.SECONDS.sleep(30);
    }

    private void cancelShutdownTimer() {
        if (shutdownTask != null && !shutdownTask.isDone()) {
            shutdownTask.cancel(false);
            log.info("CID STANDARD [{}] PREVIOUS TIMER CANCELED", campaignId);
        }
    }

    private void processQueue() {
        while (running.get() || !processedDataQueue.isEmpty()) {
            if (Thread.currentThread().isInterrupted()) break;
            try {
                log.info("CID STANDARD [{}] BEFORE DRAIN QUEUE SIZE: {}", campaignId, processedDataQueue.size());

                DeliveryEvent first = processedDataQueue.take();
                List<DeliveryEvent> batch = new ArrayList<>();
                batch.add(first);
                processedDataQueue.drainTo(batch, drainBatchSize - 1);
                if (!batch.isEmpty()) {
                    log.info("CID STANDARD [{}] BATCH PROCESSED: {}", campaignId, batch);
                    updateDatabaseForDelivery(batch);
                } else {
                    TimeUnit.MILLISECONDS.sleep(500);
                }
            } catch (Exception e) {
                log.error("CID STANDARD [{}] PROCESS QUEUE: {}", campaignId, e.getMessage(), e);
            } finally {
                log.info("CID STANDARD [{}] AFTER DRAIN QUEUE SIZE: {}", campaignId, processedDataQueue.size());
            }
        }
    }

    private void checkDrain() {
        try {
            int remainingCapacity = processedDataQueue.remainingCapacity();

            if (remainingCapacity < 1_000) {
                log.warn("CID STANDARD [{}] processedDataQueue NEARLY FULL ({} LEFT), SKIPPING DRAIN", campaignId, remainingCapacity);
                return;
            }

            List<DeliveryEvent> resultList = new ArrayList<>();
            marketingCampaign.drainEventsTo(resultList, Math.min(batchSize, remainingCapacity));

            int accepted = 0;

            for (DeliveryEvent event : resultList) {
                boolean offered = processedDataQueue.offer(event, 2, TimeUnit.SECONDS); // ожидание до 2 сек
                if (offered) {
                    accepted++;
                } else {
                    log.warn("CID STANDARD [{}] Failed to enqueue delivery event: {}", campaignId, event);
                    break;
                }
            }

            if (accepted > 0) {
                long totalDelivered = deliveredCount.addAndGet(accepted);
                campaignRepository.updateRedisStatisticsByDelivered(campaignId, totalDelivered);
                log.info("CID STANDARD [{}] STATS UPDATED DELIVERED = {}", campaignId, totalDelivered);
            }

//            processedDataQueue.addAll(resultList);
//            log.info("CID STANDARD [{}] DRAINED DELIVERY COUNT: {}", campaignId, resultList.size());

//            //TODO maybe later moved to processQueue()
//            if (!resultList.isEmpty()) {
//                long totalDelivered = deliveredCount.addAndGet(resultList.size());
//                campaignRepository.updateRedisStatisticsByDelivered(campaignId, totalDelivered);
//                log.info("CID STANDARD [{}] STATS UPDATED DELIVERED = {}", campaignId, totalDelivered);
//            }
        } catch (Exception e) {
            log.error("CID STANDARD [{}] CHECK DRAIN: {}", campaignId, e.getMessage(), e);
        }
    }

    private void updateDatabaseForDelivery(List<DeliveryEvent> batch) {
        try {
            campaignRepository.updateDeliveryStatusStandard(batch);
            log.info("CID STANDARD [{}] updated with {} records", campaignId, batch.size());
        } catch (Exception e) {
            log.error("Failed to update database, retrying batch. Error: {}", e.getMessage(), e);
//            processedDataQueue.addAll(batch); // Maybe try later
        }
    }

    public void resume() {
        //TODO potential problem when server was restart - no running campaign
        paused.set(false);
        cancelShutdownTask();
        log.warn("CID STANDARD [{}] RESUMED", campaignId);
    }

    private void finishCampaign() {
        changeStatus(CampaignStatus.FINISHING);
    }

    private void finalizeCampaign() {
        changeStatus(CampaignStatus.FINALIZING);
    }

    private void changeStatus(CampaignStatus newStatus) {
        campaignRepository.updateStatusByCid(campaignId, newStatus);
    }

    @Override
    public void stop() {
        log.info("CID STANDARD [{}] START STOPPING...", campaignId);

        running.set(false);

        try {
            deliveredCount.set(0);
            failedCount.set(0);
            lastId.set(0);
            log.info("CID STANDARD [{}] RESET STATISTICS", campaignId);
        } catch (Exception e) {
            log.error("CID STANDARD [{}] STOP: {}", campaignId, e.getMessage(), e);
        }

        try {
            while (!processedDataQueue.isEmpty()) {
                TimeUnit.SECONDS.sleep(5);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        cancelShutdownTask();
        shutdownScheduler.shutdownNow();
        drainScheduler.shutdownNow();
        executorService.shutdown();

        log.info("CID STANDARD [{}] CAMPAIGN STOPPED", campaignId);
    }

    private void cancelShutdownTask() {
        if (shutdownTask != null && !shutdownTask.isDone()) {
            shutdownTask.cancel(false);
            isTimerStarted.set(false);
            log.info("CID STANDARD [{}] SHUTDOWN TIMER CANCELED", campaignId);
        }
    }

    public void awaitTermination() throws InterruptedException {
        if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
            executorService.shutdownNow();
        }

        if (!drainScheduler.awaitTermination(10, TimeUnit.SECONDS)) {
            drainScheduler.shutdownNow();
        }
    }

    public boolean isPaused() {
        return paused.get();
    }
}
