package com.octomobi.backend.service.session.impl;

import com.octomobi.backend.dto.CommandDto;
import com.octomobi.backend.service.crypt.ScpAttributes;
import com.octomobi.backend.service.session.Campaign;
import com.octomobi.backend.service.session.SessionInitData;
import com.octomobi.backend.service.session.SessionResultData;
import com.octomobi.backend.service.session.SessionThreadPool;
import com.octomobi.backend.service.session.storage.Storage;
import com.octomobi.backend.service.session.task.impl.StartTask;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import java.util.Collection;
import java.util.List;

@Slf4j
public class CampaignImpl implements Campaign {
    private final @NonNull SessionThreadPool threadPool;
    private final @NonNull Storage sessionStorage;


    private final int campaignId;

    public CampaignImpl(
            int campaignId,
            @NonNull SessionThreadPool threadPool,
            @NonNull Storage sessionStorage
    ) {
        this.campaignId = campaignId;
        this.threadPool = threadPool;
        this.sessionStorage = sessionStorage;
        sessionStorage.createCampaignData(this.campaignId);
    }



    @Override
    public int newSession(
            @NonNull String shortNumber,
            @NonNull String msisdn,
            long startCounter,
            @NonNull ScpAttributes scp,
            @NonNull List<CommandDto> commands,
            @NonNull String topicName) {

        int sessionId = sessionStorage.createSession(
                campaignId,
                new SessionInitData(
                        shortNumber,
                        msisdn,
                        scp,
                        commands.stream().map(CommandDto::getInstruction).toList(),
                        startCounter,
                        topicName
                )
        );

        threadPool.submit(msisdn.hashCode(), new StartTask(
                sessionId,
                msisdn
        ));
        log.info("start session id = {}",sessionId);
        return sessionId;
    }

    @Override
    //количество активных сессий в работе
    public int runningSessionCount() {
        return sessionStorage.getSessionCount(campaignId);
    }

    @Override
    public int drainSessionResultTo(Collection<SessionResultData> result, int limit) {
        return sessionStorage.drainSessionResultTo(campaignId, result, limit);
    }

    @Override
    public void close() {
        sessionStorage.closeCampaignData(this.campaignId);
    }

}
