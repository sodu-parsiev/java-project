package com.octomobi.backend.service.session.task.impl;

import com.octomobi.backend.service.session.SessionState;
import com.octomobi.backend.service.session.task.SessionTask;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;


@Slf4j
public class StartTask extends SessionTask {

    public StartTask(
            int sessionId,
        @NonNull String msisdn

    ) {
        super(sessionId, msisdn);
    }

    @Override
    protected Optional<SessionState> run() {
        log.info("start session {}",getSession().getMsisdn());
        prolongSession();
        scheduleSessionEndTimer();
        String currentCommand = getSession().getNextCommand().orElseThrow();
        sendCommand(currentCommand);
        return Optional.empty();
    }
}
