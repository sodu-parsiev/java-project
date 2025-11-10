package com.octomobi.backendmarketing.service.session.impl;

import com.octomobi.backendmarketing.config.AppProperties;
import com.octomobi.backendmarketing.mq.SmscSender;
import com.octomobi.backendmarketing.service.crypt.SmsEncoderDecoder;
import com.octomobi.backendmarketing.service.session.storage.Storage;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor

@Service
public class PushTaskPoolDataProvider {
    private final @NonNull SmscSender sender;
    private final @NonNull Storage mem;
    private final @NonNull AppProperties properties;

    private final @NonNull ThreadLocal<ThreadPoolData> threadData = ThreadLocal.withInitial(this::create);

    private ThreadPoolData create() {
        return new ThreadPoolData(
                new SmsEncoderDecoder(properties.internalBufferSize()),
                sender,
                mem,
                properties
        );
    }

    public ThreadPoolData get()  {
        return threadData.get();
    }

    public void clear()  {
        threadData.remove();
    }

}
