package com.octomobi.backend.service.session;

import com.octomobi.backend.service.crypt.ScpAttributes;
import lombok.NonNull;

import java.time.Instant;
import java.util.List;

public record SessionData(
        int sessionId,
        int campaignId,
        @NonNull String shortNumber,
        @NonNull String msisdn,
        @NonNull ScpAttributes scp,
        @NonNull List<String> commands,
        long lastUsedCntr,
        @NonNull String destinationTopicName,
        Instant deleteAt,
        int nextCommandIndex,
        SessionState state
) {

    public static SessionData fromInitData(
            int sessionId,
            int campaignId,
            SessionInitData init
    ) {
        return new SessionData(
                sessionId,
                campaignId,
                init.shortNumber(),
                init.msisdn(),
                init.scp(),
                init.commands(),
                init.startCounter(),
                init.topicName(),
                null,
                0,
                SessionState.STARTED
        );
    }
}
