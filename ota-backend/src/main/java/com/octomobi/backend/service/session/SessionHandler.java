package com.octomobi.backend.service.session;

import com.octomobi.backend.service.crypt.ScpAttributes;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NonNull;
import lombok.Setter;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@AllArgsConstructor
public class SessionHandler {

    public static SessionHandler createFrom(
            @NonNull SessionData record
    ) {
        return new SessionHandler(
                record.sessionId(),
                record.campaignId(),
                record.shortNumber(),
                record.msisdn(),
                record.scp(),
                record.commands(),
                record.destinationTopicName(),
                record.lastUsedCntr(),
                record.nextCommandIndex(),
                record.state(),
                record.deleteAt(),
                null,
                null,
                null
        );
    }


    @Getter
    @Setter
    private final int sessionId;
    @Getter
    private final int campaignId;
    @Getter
    private final @NonNull String shortNumber;
    @Getter
    private final @NonNull String msisdn;
    @Getter
    private final @NonNull ScpAttributes scp;

    @Getter
    private final @NonNull List<String> commands;

    @Getter
    private final @NonNull String destinationTopicName;


    @SuppressWarnings("all")
    @Getter
    @Setter
    @NonNull
    private long lastUsedCntr;

    private int nextCommandIndex;

    @Getter
    @Setter
    private SessionState state;

    @Getter
    @Setter
    private Instant deleteAt;

    @Getter
    @Setter
    private Byte lastScStatus;

    @Getter
    @Setter
    private Short lastSWStatus;

    @Getter
    @Setter
    private Long lastReceivedCntr;


    public SessionData getRecord() {
        return new SessionData(
                sessionId,
                campaignId,
                shortNumber,
                msisdn,
                scp,
                commands,
                lastUsedCntr,
                destinationTopicName,
                deleteAt,
                nextCommandIndex,
                state
        );

    }

    public Optional<String> getNextCommand()  {
        if(nextCommandIndex >= commands.size()) {
            return Optional.empty();
        }
        return Optional.of(commands.get(nextCommandIndex++));
    }
}
