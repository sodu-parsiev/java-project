package com.octomobi.backendmarketing.service.session.storage.impl;

import com.octomobi.backendmarketing.dto.DeliveryEvent;
import com.octomobi.backendmarketing.service.session.storage.PushData;
import com.octomobi.backendmarketing.service.session.storage.Storage;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@Primary
@RequiredArgsConstructor
public class MemStorage implements Storage {

    private @NonNull ConcurrentHashMap<Integer, CampaignMemoryHandler> campaigns = new ConcurrentHashMap<>();
    private @NonNull ConcurrentHashMap<String, PushData> pushDataMap = new ConcurrentHashMap<>();
    @RequiredArgsConstructor
    public static class CampaignMemoryHandler {
        private @NonNull AtomicInteger pushCount = new AtomicInteger(0);
        private @NonNull ConcurrentLinkedQueue<DeliveryEvent> events  = new ConcurrentLinkedQueue<>();

    }

    @Override
    public void createCampaignData(int campaignId) {
        CampaignMemoryHandler old = campaigns.putIfAbsent(campaignId, new CampaignMemoryHandler());
        if(old!=null) throw new IllegalStateException("campaign with id = "+campaignId+ " already registered");
    }

    @Override
    public void deleteCampaignData(int campaignId) {
        CampaignMemoryHandler old = campaigns.remove(campaignId);
        if(old==null) throw new IllegalStateException("campaign with id = "+campaignId+ " already closed");
    }

    @Override
    public int getEventsCount(int campaignId) {
        return getHandler(campaignId).events.size();
    }

    @Override
    public Optional<PushData> getDecrementedPush(@NonNull String corrrelationId) {
        PushData data = pushDataMap.get(corrrelationId);
        if(data == null) return Optional.empty();
        PushData newData = new PushData(data.getCampaignId(),data.getPushQueued(),data.getMsisdn(), data.getDeliveryCounter()-1, data.getApiKey());
        pushDataMap.put(corrrelationId, newData);
        return Optional.of(newData);
    }


    private CampaignMemoryHandler getHandler(int campaignId) {
        return Optional.ofNullable(campaigns.get(campaignId)).orElseThrow(() -> new IllegalStateException("campaign with id = "+campaignId+" not found"));
    }



    @Override
    public boolean registerPush(int campaignId, String msisdn, @NonNull String shortNumber, @NonNull LocalDateTime pushQueuedDateTime, @NonNull String correlationId, int deliveryCounter, String apiKey) {
        getHandler(campaignId).pushCount.incrementAndGet();
        pushDataMap.put(correlationId, new PushData(campaignId, pushQueuedDateTime,msisdn, deliveryCounter,apiKey));
        return true;
    }

    @Override
    public boolean registerFeedback(int campaignId, @NonNull String msisdn, @NonNull String shortNumber, byte feedbackId) {
        throw new UnsupportedOperationException("feedback not registrered");
        //return getHandler(campaignId).events.add(new FeedbackEvent(campaignId,msisdn,feedbackId));
    }

    @Override
    public boolean registerDelivery(int campaignId,
                                    @NonNull String msisdn,
                                    @NonNull String shortNumber,
                                    @NonNull LocalDateTime pushSentDateTime,
                                    @NonNull LocalDateTime receivedDateTime,
                                    @NonNull String deliveryStatus,
                                    String apiKey) {
        return getHandler(campaignId).events.add(
                new DeliveryEvent(campaignId,
                    msisdn,
                    pushSentDateTime,
                    receivedDateTime,
                    deliveryStatus, apiKey));
    }


    @Override
    public int drainEventTo(int campaignId, @NonNull Collection<DeliveryEvent> result, int limit) {
        CampaignMemoryHandler handler = getHandler(campaignId);
        DeliveryEvent data;
        int remaining = limit;
        while( remaining>0 && (data=handler.events.poll())!=null) {
            result.add(data);
            remaining--;
        }
        return limit - remaining;
    }
}
