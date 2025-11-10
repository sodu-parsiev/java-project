package com.octomobi.backend.service.session.impl;

import com.octomobi.backend.config.AppProperties;
import com.octomobi.backend.service.crypt.SmsEncoderDecoder;
import com.octomobi.backend.service.mq.Sender;
import com.octomobi.backend.service.session.SessionThreadPool;
import com.octomobi.backend.service.session.storage.Storage;
import lombok.Data;
import lombok.NonNull;


@Data
public class ThreadPoolData {
    private final @NonNull SmsEncoderDecoder encdec;
    private final @NonNull Sender sender;
    private final @NonNull Storage sessionStorage;
    private final @NonNull SessionThreadPool pool;
    public final @NonNull AppProperties properties;
}
