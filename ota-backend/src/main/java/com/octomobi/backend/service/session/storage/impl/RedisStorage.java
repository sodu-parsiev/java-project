package com.octomobi.backend.service.session.storage.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.octomobi.backend.service.session.SessionData;
import com.octomobi.backend.service.session.SessionInitData;
import com.octomobi.backend.service.session.SessionResultData;
import com.octomobi.backend.service.session.storage.Storage;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@RequiredArgsConstructor
public class RedisStorage implements Storage {
    private final @NonNull RedisOperations<String, String> rt;
    private final @NonNull ObjectMapper mapper;
    private static final @NonNull String  SESSION_ID_SEQ = "session_id_seq";

    private  enum FieldType {
        STATE,
        RUNNING,
        RESULTS
    }

     private String getCampaignKey(int campaignId, @NonNull FieldType type) {
         return "campaign:"+campaignId+":"+type.name().toLowerCase();
     }
    private String getDispatchKey(@NonNull String msisdn) {
        return "dispatch:"+msisdn;
    }
    private String getSessionKey(@NonNull int sessionId) {
        return "session:"+sessionId;
    }

    private SessionData parseSessionData(@NonNull String data) {
         return parse(data, SessionData.class);
    }
    private SessionResultData parseSessionResult(@NonNull String data) {
        return parse(data, SessionResultData.class);
    }

    @SneakyThrows
    private <T> T parse(@NonNull String data, Class<T> clazz) {
         return mapper.readValue(data,clazz);
    }

    @Override
    public void createCampaignData(int campaignId) {
     String key = getCampaignKey(campaignId, FieldType.STATE);
        Boolean bl = rt.opsForValue().setIfAbsent(key, "OK");
        if(!Boolean.TRUE.equals(bl)) {
            throw new IllegalStateException("campaign with id = " +campaignId+ " already registered");
        }
        rt.opsForValue().set(getCampaignKey(campaignId,FieldType.RUNNING),"0");
        log.info("create campaign id = {}", campaignId);
    }

    @Override
    public void closeCampaignData(int campaignId) {

        rt.opsForValue().getAndDelete(getCampaignKey(campaignId, FieldType.RUNNING));
        rt.opsForValue().getAndDelete(getCampaignKey(campaignId, FieldType.STATE));
        log.info("close campaign id = {}", campaignId);
    }

    @Override
    public int getSessionCount(int campaignId) {
        return Integer.parseInt(Objects.requireNonNull(rt.opsForValue().get(getCampaignKey(campaignId, FieldType.RUNNING))));
    }


    @Override
    @SneakyThrows
    public int createSession(int campaignId, @NonNull SessionInitData initSession) {
        int sessionId = Objects.requireNonNull(rt.opsForValue().increment(SESSION_ID_SEQ)).intValue();
        SessionData session = SessionData.fromInitData(
                sessionId,
                campaignId,
                initSession
        );
        boolean ws1 = Boolean.TRUE.equals(rt.opsForValue().setIfAbsent(getDispatchKey(session.msisdn()), String.valueOf(sessionId)));
        if(!ws1) {
            throw new IllegalArgumentException("session already registered with msisdn = "+ initSession.msisdn());
        }
        boolean ws2 = Boolean.TRUE.equals(
                rt.opsForValue()
                        .setIfAbsent(
                                getSessionKey(sessionId),
                                mapper.writeValueAsString(session)));
        if(!ws2) {
            throw new IllegalArgumentException("session with id = "+session.sessionId()+" already exists");
        }
        rt.opsForValue().increment(getCampaignKey(campaignId, FieldType.RUNNING));
        return sessionId;
    }

    @Override
    @SneakyThrows
    public void finishSession(int sessionId, SessionResultData result) {
        SessionData data = Optional.ofNullable(rt.opsForValue().getAndDelete(
               getSessionKey(sessionId)
                )).map(this::parseSessionData).orElseThrow();


        int oldSessionId = Optional.ofNullable(
                rt
                        .opsForValue()
                        .getAndDelete(getDispatchKey(data.msisdn()))).map(Integer::valueOf).orElseThrow().intValue();
        if(oldSessionId != sessionId) {
            throw new IllegalArgumentException("assert failed "+oldSessionId+" != "+ sessionId);
        }

        rt.opsForList().leftPush(
                getCampaignKey(data.campaignId(), FieldType.RESULTS),
                mapper.writeValueAsString(result)
        );
        rt.opsForValue().decrement(getCampaignKey(data.campaignId(), FieldType.RUNNING));
    }


    @Override
    public Optional<SessionData> searchSessionData(@NonNull String msisdn) {
        return Optional.ofNullable(rt.opsForValue().get(getDispatchKey(msisdn))).map(Integer::valueOf).map( val ->
                rt.opsForValue().get(getSessionKey(val))).map(this::parseSessionData);
    }

    @Override
    public Optional<SessionData> getSessionData(int sessionId) {
        Optional<SessionData> data = Optional.ofNullable(rt.opsForValue().get(getSessionKey(sessionId))).map(this::parseSessionData);
        return data;


    }

    @Override
    @SneakyThrows
    public void updateSessionData(SessionData data) {
        Boolean res = rt.opsForValue()
                .setIfPresent(
                        getSessionKey(data.sessionId()),
                        mapper.writeValueAsString(data));
        if(!Boolean.TRUE.equals(res)) {
            throw new IllegalArgumentException("session with "+data.sessionId()+" not exists");
        }
    }

    @Override
    public int drainSessionResultTo(int campaignId, Collection<SessionResultData> result, int limit) {
        List<SessionResultData> res = Optional.ofNullable(rt.opsForList().rightPop(
                getCampaignKey(campaignId, FieldType.RESULTS),
                limit
        )).orElse(Collections.emptyList()).stream().map(this::parseSessionResult).toList();
        result.addAll(res);
        return res.size();
    }
}
