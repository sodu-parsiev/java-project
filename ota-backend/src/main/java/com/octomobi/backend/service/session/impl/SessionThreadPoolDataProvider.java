package com.octomobi.backend.service.session.impl;

import com.octomobi.backend.config.AppProperties;
import com.octomobi.backend.service.crypt.SmsEncoderDecoder;
import com.octomobi.backend.service.mq.Sender;
import com.octomobi.backend.service.session.SessionThreadPool;
import com.octomobi.backend.service.session.storage.Storage;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor

@Service
public class SessionThreadPoolDataProvider {
    private final @NonNull Sender sender;
    private final @NonNull Storage mem;
    private final @NonNull AppProperties properties;

    @Setter
    private SessionThreadPool pool = null;
    private final @NonNull ThreadLocal<ThreadPoolData> threadData = ThreadLocal.withInitial(this::create);

    private ThreadPoolData create() {
        return new ThreadPoolData(
                new SmsEncoderDecoder(properties.internalBufferSize()),
                sender,
                mem,
                pool,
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
