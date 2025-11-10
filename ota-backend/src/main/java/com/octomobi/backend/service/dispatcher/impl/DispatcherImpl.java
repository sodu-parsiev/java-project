package com.octomobi.backend.service.dispatcher.impl;

import com.octomobi.backend.service.dispatcher.Dispatcher;
import com.octomobi.backend.service.session.SessionData;
import com.octomobi.backend.service.session.SessionThreadPool;
import com.octomobi.backend.service.session.storage.Storage;
import com.octomobi.backend.service.session.task.impl.ReplyTask;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class DispatcherImpl implements Dispatcher {
    private final @NonNull SessionThreadPool pool;
    private final @NonNull Storage sessionStorage;

    @Override
    public void dispatchSubmit(@NonNull String msisdn, @NonNull String shortCode, @NonNull String data) {
        try {
            if(!data.startsWith("0271")) {
                log.info("not ota message received - {}", data);
                return;
            }
            Optional<SessionData> session = sessionStorage.searchSessionData(msisdn);
            if(session.isEmpty()) {
                log.info("unknown session for msiddn={} message={}", msisdn, data);
                return;
            }
            int sessionId = session.get().sessionId();
            log.info("data for session={} msisdn={} data={}", sessionId, msisdn, data);
            pool.submit(msisdn.hashCode(), new ReplyTask(sessionId, msisdn,  data));
        } catch (Exception e) {
            log.error("dispatcher error ",e);
        }
    }
}
