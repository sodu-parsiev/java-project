package com.octomobi.backendmarketing.service;

import com.octomobi.backendmarketing.service.campaign.CampaignProcessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class ShutdownHandler implements SmartLifecycle {
    private final CampaignService campaignService;

    private boolean running = false;

    @Override
    public void start() {
        running = true;
    }

    @Override
    public void stop() {
        log.info("SHUTTING DOWN MARKETING BACKEND...");
//        ConcurrentHashMap<Long, CampaignProcessorOld> activeCampaignList = campaignService.getActiveCampaignList();
        ConcurrentHashMap<Integer, CampaignProcessor> activeCampaignList = campaignService.getActiveCampaignList();

        activeCampaignList.forEach(1L, (key, processor) -> {
            campaignService.updateCampaignStats(key);
            processor.stop();
        });

        campaignService.clearActiveCampaignList();

        log.info("SHUTDOWN COMPLETED");
    }

    @Override
    public boolean isRunning() {
        return running;
    }
}
