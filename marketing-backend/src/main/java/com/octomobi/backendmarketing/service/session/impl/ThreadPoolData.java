package com.octomobi.backendmarketing.service.session.impl;

import com.octomobi.backendmarketing.config.AppProperties;
import com.octomobi.backendmarketing.mq.SmscSender;
import com.octomobi.backendmarketing.service.crypt.SmsEncoderDecoder;
import com.octomobi.backendmarketing.service.session.storage.Storage;
import lombok.Data;
import lombok.NonNull;


@Data
public class ThreadPoolData {
    private final @NonNull SmsEncoderDecoder encdec;
    private final @NonNull SmscSender sender;
    private final @NonNull Storage sessionStorage;
    public final @NonNull AppProperties properties;
}
