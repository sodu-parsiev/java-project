package com.octomobi.backend.service.session.storage.impl;

import com.octomobi.backend.service.session.CampaignDescriptor;
import com.octomobi.backend.service.session.SessionData;
import com.octomobi.backend.service.session.SessionInitData;
import com.octomobi.backend.service.session.SessionResultData;
import com.octomobi.backend.service.session.storage.Storage;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
public class MemoryStorage implements Storage {

    private final ConcurrentHashMap<Integer, CampaignDescriptor> campaigns = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<Integer, SessionData> sessions  = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Integer> dispatchMap  = new ConcurrentHashMap<>();

     private final AtomicInteger sessionIdSequence = new AtomicInteger(0);


    @Override
    public void createCampaignData(int campaignId) {
        CampaignDescriptor desc = new CampaignDescriptor(campaignId);
        CampaignDescriptor old = campaigns.putIfAbsent(campaignId, desc);
        if(old!=null) {
            throw new IllegalStateException("campaign with id = " +campaignId+ " already registered");
        }
    }

    @Override
    public void closeCampaignData(int campaignId) {
        campaigns.remove(campaignId);
    }

    @Override
    public int getSessionCount(int campaignId) {
        return getCampaign(campaignId).running.get();
    }

    private CampaignDescriptor getCampaign(int campaignId) {
        return Optional.ofNullable(campaigns.get(campaignId)).orElseThrow();
    }

    @Override
    public int createSession(int campaignId, @NonNull SessionInitData initSession) {
        CampaignDescriptor descr = getCampaign(campaignId);
        int sessionId =  sessionIdSequence.getAndIncrement();
        SessionData session = SessionData.fromInitData(
                sessionId,
                campaignId,
                initSession
        );
        Integer oldSessionId = dispatchMap.putIfAbsent(session.msisdn(), sessionId);
        if(oldSessionId!=null) {
            throw new IllegalArgumentException("session with id = "+oldSessionId+" already registered with msisdn = "+ initSession.msisdn());
        }
        SessionData oldSession = sessions.putIfAbsent(sessionId, session);
        if(oldSession!=null) {
            throw new IllegalArgumentException("session with id = "+session.sessionId()+" already exists");
        }
        descr.running.incrementAndGet();
        return sessionId;
    }

    @Override
    public void finishSession(int sessionId, SessionResultData result) {
        SessionData data = sessions.remove(sessionId);
        Integer oldSessionId = dispatchMap.remove(data.msisdn());
        if(oldSessionId != sessionId) {
            throw new IllegalArgumentException("assert failed "+oldSessionId+" != "+ sessionId);
        }
        CampaignDescriptor descr = getCampaign(data.campaignId());
        descr.results.add(result);
        descr.running.decrementAndGet();
    }


    @Override
    public Optional<SessionData> searchSessionData(@NonNull String msisdn) {
        return Optional.ofNullable(dispatchMap.get(msisdn)).map(sessions::get);
    }

    @Override
    public Optional<SessionData> getSessionData(int sessionId) {
        return Optional.ofNullable(sessions.get(sessionId));
    }

    @Override
    public void updateSessionData(SessionData data) {
        SessionData oldSession = sessions.computeIfPresent(data.sessionId(),(k,v) -> data);
        if(oldSession==null) {
            throw new IllegalArgumentException("session with "+data.sessionId()+" not exists");
        }
    }

    @Override
    public int drainSessionResultTo(int campaignId, Collection<SessionResultData> result, int limit) {
        CampaignDescriptor descr = getCampaign(campaignId);
        SessionResultData sr;
        int remaining = limit;
        while( remaining>0 && (sr=descr.results.poll())!=null) {
            result.add(sr);
            remaining--;
        }
        return limit - remaining;
    }

}
