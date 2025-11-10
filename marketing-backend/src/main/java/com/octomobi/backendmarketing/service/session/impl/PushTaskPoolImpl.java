package com.octomobi.backendmarketing.service.session.impl;

import com.octomobi.backendmarketing.service.session.PushTaskPool;
import com.octomobi.backendmarketing.service.session.task.CommonTask;
import lombok.Getter;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@Service
public class PushTaskPoolImpl implements PushTaskPool {
    private PushTaskPoolDataProvider provider;
    private ScheduledExecutorService[] services;

    @Getter
    private final int threadCount;

    public PushTaskPoolImpl(
            @Value("${app.sessionPoolThreadCount}") int threadCount
    ) {
        this.threadCount = threadCount;
    }

    public void start(PushTaskPoolDataProvider provider) {
        this.provider = provider;
        ScheduledExecutorService[] tmp = new ScheduledExecutorService[threadCount];
        this.services = tmp;
        IntStream.range(0, threadCount).forEach(a -> tmp[a] = Executors.newSingleThreadScheduledExecutor());

    }


    @Override
    public  void submit(int hash, @NonNull CommonTask task) {
        services[(hash>0?hash:-hash)%threadCount].submit(() -> task.runTask(provider.get()));
    }

    @Override
    public void schedule(int hash, @NonNull CommonTask task, long value, @NonNull TimeUnit unit) {
        services[(hash>0?hash:-hash)%threadCount].schedule(() -> task.runTask(provider.get()), value, unit);
    }

    @Override
    public void close() {
        provider.clear();
        Stream.of(services).forEach(
                ExecutorService::shutdown
        );
        services = null;
    }

}
