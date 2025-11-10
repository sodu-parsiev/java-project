package com.octomobi.backend.service.session.task.impl;

import com.octomobi.backend.service.session.SessionHandler;
import com.octomobi.backend.service.session.SessionState;
import com.octomobi.backend.service.session.task.SessionTask;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.util.Optional;


@Slf4j
public class TimerTask extends SessionTask {


    public TimerTask(
            int sessionId,
        @NonNull String msisdn

    ) {
        super(sessionId, msisdn);
    }

    @Override
    protected Optional<SessionState> run() {
        log.info("timer event for {}",sessionId);
        @NonNull SessionHandler session = getSession();
        Instant now = Instant.now();
        Instant deleteAt = session.getDeleteAt();
        if(now.isBefore(deleteAt)) {
            scheduleSessionEndTimer();
            return Optional.empty();
        }
        log.info("timer triggered");
        return Optional.of(SessionState.FINISHED_ERR_TIMEOUT);
//        log.info("timeout raised for {}",sessionId);
//        prolongSession();
//        scheduleSessionEndTimer();
//        // just try to send next command
//        long cntr = getSession().getLastUsedCntr();
//        getSession().setLastUsedCntr(cntr+1);
//        Optional<String> command = getSession().getNextCommand();
//        if(command.isEmpty()) {
//            return Optional.of(SessionState.FINISHED_OK) ;
//        }
//        sendCommand(command.get());
//        return Optional.empty();
    }
}
