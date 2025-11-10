package com.octomobi.backend.service.session.storage;

import com.octomobi.backend.service.session.SessionData;
import com.octomobi.backend.service.session.SessionInitData;
import com.octomobi.backend.service.session.SessionResultData;
import lombok.NonNull;

import java.util.Collection;
import java.util.Optional;

public interface Storage {
    void createCampaignData(int campaignId);

    void closeCampaignData(int campaignId);

    int getSessionCount(int campaignId);

    int createSession(int campaignId, @NonNull SessionInitData session);

    void finishSession(int sessionId, SessionResultData result);

    Optional<SessionData> searchSessionData(@NonNull String msisdn);
    Optional<SessionData> getSessionData(int sessionId);
    void updateSessionData(SessionData data);


    int drainSessionResultTo(int campaignId, Collection<SessionResultData> result, int limit);
}

