package com.octomobi.backendmarketing.service.session.impl;

import com.octomobi.backendmarketing.dto.DeliveryEvent;
import com.octomobi.backendmarketing.service.session.MarketingCampaign;
import com.octomobi.backendmarketing.service.session.PushTaskPool;
import com.octomobi.backendmarketing.service.session.storage.Storage;
import com.octomobi.backendmarketing.service.session.task.TaskData;
import com.octomobi.backendmarketing.service.session.task.impl.SendTask;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
public class MarketingCampaignImpl implements MarketingCampaign {
    private final int campaignId;
    private final @NonNull PushTaskPool threadPool;
    private final @NonNull Storage storage;

    @Override
    public void sendPush(
            @NonNull String shortNumber,
            @NonNull String msisdn,
            String topicName,
            List<String> hexSmsList,
            String apiKey
    ) {
        @NonNull String correlationId = UUID.randomUUID().toString();
        log.info("sending push for {} to {}", msisdn, topicName);
        threadPool.submit(msisdn.hashCode(), new SendTask(
                correlationId,
                new TaskData(campaignId, msisdn, shortNumber, apiKey), hexSmsList, topicName));
    }

    @Override
    public int getEventsCount() {
        return storage.getEventsCount(campaignId);
    }

    @Override
    public int drainEventsTo(Collection<DeliveryEvent> result, int limit) {
       return storage.drainEventTo(campaignId, result, limit);
    }

    @Override
    public void close() {
        storage.deleteCampaignData(campaignId);
    }
}
