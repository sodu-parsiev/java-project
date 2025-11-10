package com.octomobi.backendmarketing.service.session.storage.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.octomobi.backendmarketing.config.AppProperties;
import com.octomobi.backendmarketing.dto.DeliveryEvent;
import com.octomobi.backendmarketing.dto.Event;
import com.octomobi.backendmarketing.service.session.storage.PushData;
import com.octomobi.backendmarketing.service.session.storage.Storage;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@RequiredArgsConstructor
@Service
public class RedisStorage implements Storage {
    private final @NonNull RedisOperations<String, String> rt;
    private final @NonNull ObjectMapper mapper;
    private final @NonNull AppProperties properties;

    private static final  String MSISDN_MAP_PREFIX = "msisdn2campaign";
    private static final  String CAMPAIGN_PREFIX = "mcampaign";

     private enum Field {
         STATE,
         SENT_COUNT,
         RESULTS,

     }

     private String getCampaignKey(int campaignId, Field field) {

         String postix = switch(field) {
             case STATE -> "state";
             case SENT_COUNT -> "sentcount";
             case RESULTS -> "results";
         };
         return CAMPAIGN_PREFIX+":"+campaignId+":"+postix;
     }

    private String getCorrelationIdKey(String correlationId) {
        return MSISDN_MAP_PREFIX+":"+correlationId;
    }

    private Event parseEventData(@NonNull String data) {
         return parse(data, Event.class);
    }

    private PushData parsePushData(@NonNull String data) {
        return parse(data, PushData.class);
    }

    @SneakyThrows
    private <T> T parse(@NonNull String data, Class<T> clazz) {
         return mapper.readValue(data,clazz);
    }
    @SneakyThrows
    private <T> String serialize(T obj) {
        return mapper.writeValueAsString(obj);
    }

    @Override
    public void createCampaignData(int campaignId) {
     String key = getCampaignKey(campaignId,Field.STATE);
        Boolean bl = rt.opsForValue().setIfAbsent(key, "ACTIVE");
        if(!Boolean.TRUE.equals(bl)) {
            throw new IllegalStateException("campaign with id = " +campaignId+ " already registered");
        }
        rt.opsForValue().set(getCampaignKey(campaignId, Field.SENT_COUNT),"0");
        log.info("create campaign id = {}", campaignId);
    }

    @Override
    public void deleteCampaignData(int campaignId) {
        rt.opsForValue().getAndDelete(getCampaignKey(campaignId,Field.STATE));
        rt.opsForValue().getAndDelete(getCampaignKey(campaignId,Field.SENT_COUNT));
        log.info("close campaign id = {}", campaignId);
    }


    @Override
    public Optional<PushData> getDecrementedPush(@NonNull String correlationId) {
         String str = rt.opsForValue().get(getCorrelationIdKey(correlationId));
         if(str == null) {
             return Optional.empty();
         }
         PushData pd = parsePushData(str);
         PushData newData = new PushData(pd.getCampaignId(),pd.getPushQueued(),pd.getMsisdn(), pd.getDeliveryCounter()-1, pd.getApiKey());
        rt.opsForValue().set(getCorrelationIdKey(correlationId), serialize(newData));
        return Optional.of(newData);

    }

    @Override
    public boolean registerPush(
            int campaignId,
            @NonNull String msisdn,
            @NonNull String shortNumber,
            @NonNull LocalDateTime pushQueuedDateTime,
            @NonNull String correlationId,
            int deliveryCounter,
            String apiKey
            ) {
        rt.opsForValue().increment(getCampaignKey(campaignId,Field.SENT_COUNT));
        rt.opsForValue().set(getCorrelationIdKey(correlationId),serialize(new PushData(
                campaignId,
                pushQueuedDateTime,
                correlationId,
                deliveryCounter,
                apiKey)), Duration.of(properties.pushCacheTtlInHours(), ChronoUnit.HOURS));
        return true;
    }

    @Override
    public boolean registerFeedback(int campaignId, @NonNull String msisdn, @NonNull String shortNumber, byte feedbackId) {
        throw new UnsupportedOperationException("feedback not registrered");
    }

    @Override
    public boolean registerDelivery(
            int campaignId,
            @NonNull String msisdn,
            @NonNull String shortNumber,
            @NonNull LocalDateTime pushSentDateTime,
            @NonNull LocalDateTime receivedDateTime,
            @NonNull  String deliveryStatus,
            String apiKey) {
        Long l = rt.opsForSet().add(getCampaignKey(campaignId,Field.RESULTS),serialize(new DeliveryEvent(campaignId,msisdn, pushSentDateTime, receivedDateTime, deliveryStatus, apiKey)));
        return l.intValue() > 0;
    }

    @Override
    public int drainEventTo(int campaignId, Collection<DeliveryEvent> result, int limit) {
        AtomicInteger count = new AtomicInteger(0);
        Optional.ofNullable(
                rt.opsForSet().pop(
                        getCampaignKey(campaignId,Field.RESULTS),limit)
        ).orElse(Collections.emptyList()).stream().map(this::parseEventData).forEachOrdered(item -> {if(result.add((DeliveryEvent) item)) count.incrementAndGet();});
        return count.get();
    }

    private int getSentPushCount(int campaignId) {
        return Integer.parseInt(Objects.requireNonNull(rt.opsForValue().get(getCampaignKey(campaignId,Field.SENT_COUNT))));
    }

    @Override
    public int getEventsCount(int campaignId) {
        return (Optional.ofNullable(rt.opsForSet().size(getCampaignKey(campaignId,Field.RESULTS))).orElse(0L)).intValue();
    }

}
