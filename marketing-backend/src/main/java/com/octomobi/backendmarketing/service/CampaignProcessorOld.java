package com.octomobi.backendmarketing.service;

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
import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
public class CampaignProcessorOld {
    /*
    Что будет уметь данный класс:
    - получение списка номеров для отправки пушей по частям
    - итерация по этим номерам и передача в модуль отправки
    - подсчет "к оправке", "в процессе", "обработано".
    - почему мы не будем считывать статус обработки, как в OTA, потому что кроме кампании "sendfeedback",
      все остальные не будут ничего присылать, соответственно, мы не будем ничего ждать
    - по простому, взял из БД, отдал и ждем 24 час delivery.

    ВАЖНО: возможно нужна будет логика подгрузки данных для отправки, чтобы не ждать время селекта.
    Но тут нужно продумать алгоритм и уточнить требования у заказчика. Плюс нужна аналитика размера очереди / скорость
    отправки пакетов на SMPP пуле. Для всего этого нужно дополнительное время.
    */
    private final CampaignEntity campaignEntity;
    private final MarketingCampaign marketingCampaign;
    private final CampaignRepository campaignRepository;

    private final ExecutorService executorService = Executors.newFixedThreadPool(3);
    private final ScheduledExecutorService drainScheduler = Executors.newSingleThreadScheduledExecutor();
    private final ScheduledExecutorService shutdownScheduler = Executors.newSingleThreadScheduledExecutor();
    private ScheduledFuture<?> shutdownTask;
    private final static int batchSize = 2_000;
    private final static int drainBatchSize = 1_000;

    private final AtomicLong lastId = new AtomicLong(0L);

    private final AtomicInteger deliveredCount = new AtomicInteger(0);
    private final AtomicInteger failedCount = new AtomicInteger(0);
    private final AtomicInteger sentCount = new AtomicInteger(0);

    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicBoolean paused = new AtomicBoolean(false);
    private final AtomicBoolean isTimerStarted = new AtomicBoolean(false);
    private final AtomicBoolean isMarkAsDelivered = new AtomicBoolean(false);

    private static final int MAX_QUEUE_CAPACITY = 100_000;
    private final BlockingQueue<DeliveryEvent> processedDataQueue = new LinkedBlockingQueue<>(MAX_QUEUE_CAPACITY);

    private final static int ONE_MINUTE = 1;
    private final static int DAY_IN_MINUTES = 1450;

    private final int campaignId;
    private final int processedCount;

    public CampaignProcessorOld(CampaignEntity campaignEntity, MarketingCampaign marketingCampaign
            , CampaignRepository campaignRepository) {
        this.campaignEntity = campaignEntity;
        this.marketingCampaign = marketingCampaign;
        this.campaignRepository = campaignRepository;
        this.campaignId = Math.toIntExact(campaignEntity.getId());
        this.processedCount = campaignEntity.getProcessedCount();
    }

    public void start(boolean isNew) {
        if (isNew) {
            campaignRepository.startCampaign(campaignId);
        } else {
            Map<Object, Object> statByCampaign = campaignRepository.getStatsInRedis(campaignId);
            if (statByCampaign.isEmpty()) {
                log.error("CID [{}] RESTORE FAILED", campaignId);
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
                log.warn("checkDrain execution exceeded time limit");
                future.cancel(true);
            } catch (Exception e) {
                log.error("Error in checkDrain: {}", e.getMessage(), e);
            }
        }, 1, 1, TimeUnit.MINUTES);
    }

    private void fetchAndProcessBatch() {
        while (running.get() && !Thread.currentThread().isInterrupted()) {
            try {
                boolean allDelivered = deliveredCount.get() >= processedCount;
                boolean allSent = sentCount.get() >= processedCount;

                log.info("CID [{}] processedCount {}, sentCount {}, deliveredCount {}, isTimerStarted {}, isPaused {}, isMarkAsDelivered {}, allDelivered {}, allSent {}"
                        , campaignId, processedCount, sentCount.get(), deliveredCount.get(), isTimerStarted.get(), paused.get(), isMarkAsDelivered.get(), allDelivered, allSent);

                if (!isMarkAsDelivered.get() && allDelivered) {
                    isTimerStarted.set(false);
                    isMarkAsDelivered.set(true);
                }

                if (isTimerStarted.get()) {
                    log.info("CID [{}] Skipping the iteration because shutdown timer is on", campaignId);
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
                log.info("CID [{}] FETCHED {} MSISDN ROWS", campaignId, msisdnList.size());

                for (StandardMsisdnDto dto : msisdnList) {
                    try {
                        log.info("CID [{}] DTO: {}", campaignId, dto);
                        lastId.set(dto.getId());
                        marketingCampaign.sendPush(campaignEntity.getShortCode(), dto.getMsisdn(), getRandomQueue(campaignEntity.getQueues()), new ArrayList<>());
                    } catch (Exception e) {
                        log.error("CID [{}] Error creating session for DTO {}: {}", campaignId, dto, e.getMessage(), e);
                    } finally {
                        long newCount = sentCount.incrementAndGet();
                        log.info("CID [{}] LAST_ID {} SENT_COUNT {}", campaignId, lastId.get(), newCount);
                    }
                }

                campaignRepository.updateRedisStatisticsBySentAndLastId(campaignId, sentCount.get(), lastId.get());
                log.info("CID [{}] UPDATED STATS sentCount {} lastId {}", campaignId, sentCount.get(), lastId.get());

                TimeUnit.SECONDS.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("CID [{}] FETCH AND PROCESS BATCH: {}", campaignId, e.getMessage(), e);
            }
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

        log.info("CID [{}] START SHUTDOWN TIMER IN {} MINUTES", campaignId, minutesToWait);
        TimeUnit.SECONDS.sleep(30);
    }

    private void cancelShutdownTimer() {
        if (shutdownTask != null && !shutdownTask.isDone()) {
            shutdownTask.cancel(false);
            log.info("CID [{}] PREVIOUS TIMER CANCELED", campaignId);
        }
    }

    private void processQueue() {
        while (running.get() || !processedDataQueue.isEmpty()) {
            if (Thread.currentThread().isInterrupted()) break;
            try {
                log.info("CID [{}] BEFORE DRAIN QUEUE SIZE: {}", campaignId, processedDataQueue.size());

                DeliveryEvent first = processedDataQueue.take();
                List<DeliveryEvent> batch = new ArrayList<>();
                batch.add(first);
                processedDataQueue.drainTo(batch, drainBatchSize - 1);
                if (!batch.isEmpty()) {
                    log.info("CID [{}] BATCH PROCESSED: {}", campaignId, batch);
                    updateDatabaseForDelivery(batch);
                } else {
                    TimeUnit.MILLISECONDS.sleep(500);
                }
            } catch (Exception e) {
                log.error("CID [{}] PROCESS QUEUE: {}", campaignId, e.getMessage(), e);
            } finally {
                log.info("CID [{}] AFTER DRAIN QUEUE SIZE: {}", campaignId, processedDataQueue.size());
            }
        }
    }

    private void checkDrain() {
        try {
            int remainingCapacity = processedDataQueue.remainingCapacity();

            if (remainingCapacity < 1_000) {
                log.warn("CID [{}] processedDataQueue NEARLY FULL ({} LEFT), SKIPPING DRAIN", campaignId, remainingCapacity);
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
                    log.warn("CID [{}] Failed to enqueue delivery event: {}", campaignId, event);
                    break;
                }
            }

            if (accepted > 0) {
                long totalDelivered = deliveredCount.addAndGet(accepted);
                campaignRepository.updateRedisStatisticsByDelivered(campaignId, totalDelivered);
                log.info("CID [{}] STATS UPDATED DELIVERED = {}", campaignId, totalDelivered);
            }

//            processedDataQueue.addAll(resultList);
//            log.info("CID [{}] DRAINED DELIVERY COUNT: {}", campaignId, resultList.size());

//            //TODO maybe later moved to processQueue()
//            if (!resultList.isEmpty()) {
//                long totalDelivered = deliveredCount.addAndGet(resultList.size());
//                campaignRepository.updateRedisStatisticsByDelivered(campaignId, totalDelivered);
//                log.info("CID [{}] STATS UPDATED DELIVERED = {}", campaignId, totalDelivered);
//            }
        } catch (Exception e) {
            log.error("CID [{}] CHECK DRAIN: {}", campaignId, e.getMessage(), e);
        }
    }

    private void updateDatabaseForDelivery(List<DeliveryEvent> batch) {
        try {
            campaignRepository.updateDeliveryStatusStandard(batch);
            log.info("CID [{}] updated with {} records", campaignId, batch.size());
        } catch (Exception e) {
            log.error("Failed to update database, retrying batch. Error: {}", e.getMessage(), e);
//            processedDataQueue.addAll(batch); // Maybe try later
        }
    }

    public void pause() {
        paused.set(true);
        log.warn("CID [{}] PAUSED", campaignId);
    }

    public void resume() {
        //TODO potential problem when server was restart - no running campaign
        paused.set(false);
        cancelShutdownTask();
        log.warn("CID [{}] RESUMED", campaignId);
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

    public void stop() {
        log.info("CID [{}] START STOPPING...", campaignId);

        running.set(false);

        try {
            deliveredCount.set(0);
            failedCount.set(0);
            lastId.set(0);
            log.info("CID [{}] RESET STATISTICS", campaignId);
        } catch (Exception e) {
            log.error("CID [{}] STOP: {}", campaignId, e.getMessage(), e);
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

        log.info("CID [{}] CAMPAIGN STOPPED", campaignId);
    }

    private void cancelShutdownTask() {
        if (shutdownTask != null && !shutdownTask.isDone()) {
            shutdownTask.cancel(false);
            isTimerStarted.set(false);
            log.info("CID [{}] SHUTDOWN TIMER CANCELED", campaignId);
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

    public static String getRandomQueue(String input) {
        String[] parts = input.split(",");
        if (parts.length == 0) return null;
        Random random = new Random();
        return parts[random.nextInt(parts.length)];
    }

    public boolean isPaused() {
        return paused.get();
    }
}