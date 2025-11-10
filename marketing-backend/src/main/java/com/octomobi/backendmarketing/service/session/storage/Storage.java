package com.octomobi.backendmarketing.service.session.storage;

import com.octomobi.backendmarketing.dto.DeliveryEvent;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

public interface Storage {
    void createCampaignData(int campaignId);

    void deleteCampaignData(int campaignId);

    int getEventsCount(int campaignId);

    Optional<PushData> getDecrementedPush(String correlationid);


    boolean registerPush(
            int campaignId,
            String msisdn,
            String shortNumber,
            LocalDateTime pushQueuedDateTime,
            String correlationId,
            int deliveryCounter,
            String apiKey
    );


    boolean registerFeedback(int campaignId, String msisdn, String shortNumber, byte feedbackId);

    boolean registerDelivery(
            int campaignId,
            String msisdn,
            String shortNumber,
            LocalDateTime pushSentDateTime,
            LocalDateTime receivedDateTime,
            String deliveryStatus,
            String apiKey
    );


    int drainEventTo(int campaignId, Collection<DeliveryEvent> result, int limit);

}

