package com.octomobi.backendmarketing.service.campaign;

import com.octomobi.backendmarketing.command.CommandDataAssembler;
import com.octomobi.backendmarketing.model.CampaignEntity;
import com.octomobi.backendmarketing.repository.CampaignRepository;
import com.octomobi.backendmarketing.service.session.MarketingCampaign;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
public abstract class AbstractCampaignProcessor implements CampaignProcessor {
    protected final CampaignEntity campaignEntity;
    protected final MarketingCampaign marketingCampaign;
    protected final CampaignRepository campaignRepository;

    protected final ExecutorService executorService = Executors.newFixedThreadPool(3);
    protected final ScheduledExecutorService drainScheduler = Executors.newSingleThreadScheduledExecutor();
    protected final ScheduledExecutorService shutdownScheduler = Executors.newSingleThreadScheduledExecutor();
    protected ScheduledFuture<?> shutdownTask;

    protected final AtomicBoolean running = new AtomicBoolean(true);
    protected final AtomicBoolean paused = new AtomicBoolean(false);

    protected final int campaignId;

    protected final CommandDataAssembler assembler;

    public AbstractCampaignProcessor(CampaignEntity campaignEntity,
                                     MarketingCampaign marketingCampaign,
                                     CampaignRepository campaignRepository,
                                     CommandDataAssembler assembler) {
        this.campaignEntity = campaignEntity;
        this.marketingCampaign = marketingCampaign;
        this.campaignRepository = campaignRepository;
        this.campaignId = Math.toIntExact(campaignEntity.getId());
        this.assembler = assembler;
    }

    @Override
    public void pause() {
        paused.set(true);
        log.warn("CID [{}] PAUSED", campaignId);
    }

    @Override
    public void resume() {
        paused.set(false);
        log.warn("CID [{}] RESUMED", campaignId);
    }

    @Override
    public boolean isPaused() {
        return paused.get();
    }

    @Override
    public void stop() {
        running.set(false);
        shutdownScheduler.shutdownNow();
        drainScheduler.shutdownNow();
        executorService.shutdownNow();
        log.info("CID [{}] STOPPED", campaignId);
    }

    @Override
    public void awaitTermination() throws InterruptedException {
        executorService.awaitTermination(30, TimeUnit.SECONDS);
        drainScheduler.awaitTermination(10, TimeUnit.SECONDS);
    }
}