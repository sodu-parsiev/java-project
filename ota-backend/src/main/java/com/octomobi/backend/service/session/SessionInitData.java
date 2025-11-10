package com.octomobi.backend.service.session;

import com.octomobi.backend.service.crypt.ScpAttributes;
import lombok.NonNull;

import java.util.List;

public record SessionInitData (
        @NonNull String shortNumber,
    @NonNull String msisdn,
    @NonNull ScpAttributes scp,
    @NonNull List<String> commands,
    long startCounter,
    @NonNull String topicName
){}