package com.octomobi.backend.service.session;

import com.octomobi.backend.dto.CommandDto;
import com.octomobi.backend.service.crypt.ScpAttributes;
import lombok.NonNull;

import java.util.Collection;
import java.util.List;

public interface Campaign {

    int newSession(
            @NonNull String shortNumber,
            @NonNull String msisdn,
            long startCounter,
            @NonNull ScpAttributes scp,
            @NonNull List<CommandDto> commands,
            String topicName
    );

    int runningSessionCount();


    int drainSessionResultTo(Collection<SessionResultData> result, int limit);

    void close();
}
