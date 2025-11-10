package com.octomobi.backend.service.session.task;

import com.octomobi.backend.service.crypt.ScpAttributes;
import com.octomobi.backend.service.mq.dto.SmsRequest;
import com.octomobi.backend.service.session.SessionHandler;
import com.octomobi.backend.service.session.SessionResultData;
import com.octomobi.backend.service.session.SessionState;
import com.octomobi.backend.service.session.impl.ThreadPoolData;
import com.octomobi.backend.service.session.storage.Storage;
import com.octomobi.backend.service.session.task.impl.TimerTask;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.nio.ByteBuffer;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RequiredArgsConstructor
@Slf4j
public abstract class SessionTask {
    public final @NonNull int sessionId;
    public final @NonNull String msisdn;
    private static final int PARK_INTERVAL_IN_SEC= 1 ; // 5 sec
    private ThreadPoolData threadPoolData;
    private SessionHandler session;

    protected ThreadPoolData getThreadPoolData() {
        return threadPoolData;
    }

    protected SessionHandler getSession() {
        return session;

    }

    protected void scheduleSessionEndTimer() {
        long intervalSec = Duration.between(Instant.now(), getSession().getDeleteAt() ).toSeconds();
        intervalSec = (intervalSec>0?intervalSec:0) + PARK_INTERVAL_IN_SEC;
        log.info("plolong to {}",intervalSec);
        threadPoolData.getPool().schedule(
                msisdn.hashCode(),
                new TimerTask(
                    sessionId,
                    msisdn
                ),
                intervalSec,
                TimeUnit.SECONDS
        );
    }

    protected void prolongSession() {
        session.setDeleteAt(Instant.now().plusSeconds(threadPoolData.properties.sessionTtlSec()));

    }

    protected void finishSession(SessionState state, Byte scStatus, Short swStatus, Long actualCntr) {
        log.info("finish session {} {} {}",getSession().getSessionId(), getSession().getMsisdn(), state);

        session.setState(state);
        SessionResultData sr = new SessionResultData(
                session.getCampaignId(),
                session.getSessionId(),
                session.getShortNumber(),
                session.getMsisdn(),
                session.getLastUsedCntr()+1,
                state,
                scStatus,
                swStatus,
                actualCntr
        );
        threadPoolData.getSessionStorage().finishSession(sessionId, sr);
    }

    protected void sendCommand(@NonNull String command) {
        ScpAttributes attr = session.getScp();
        List<ByteBuffer> smsList = threadPoolData.getEncdec().cmdToSms(
                ByteBuffer.wrap(HexFormat.of().parseHex(command)).asReadOnlyBuffer(),
                attr,
                session.getLastUsedCntr()
        );
        smsList.forEach( message  -> threadPoolData.getSender().send(session.getDestinationTopicName(),new SmsRequest(
                UUID.randomUUID().toString(),
                session.getShortNumber(),
                session.getMsisdn(),
                HexFormat.of().formatHex(message.array()))
        ));

    }
    public void runTask(@NonNull ThreadPoolData threadPoolData) {
        try {
            this.threadPoolData = threadPoolData;
            Storage mem = threadPoolData.getSessionStorage();
            session = mem.getSessionData(sessionId).map(SessionHandler::createFrom).orElse(null);
            if(session==null) {
                log.warn("session not found for sessionId = {}",sessionId);
                return;
            }
            Optional<SessionState> result = run();
            //TODO: if SessionHandler Not changed skip next step
            threadPoolData.getSessionStorage().updateSessionData(session.getRecord());
            result.ifPresent(state -> {
                finishSession(
                        state,
                    session.getLastScStatus(),
                    session.getLastSWStatus(),
                    session.getLastReceivedCntr()
                );
            });
        } catch (Exception e) {
            log.error("task error", e);
            finishSession(SessionState.FINISHED_ERR_UNKNOWN, null, null, null);
        } finally {
            this.session = null;
            this.threadPoolData = null;
        }

    }
    

    protected abstract Optional<SessionState> run();

}
