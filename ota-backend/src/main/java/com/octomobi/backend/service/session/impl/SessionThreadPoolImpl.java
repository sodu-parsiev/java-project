package com.octomobi.backend.service.session.impl;

import com.octomobi.backend.service.session.SessionThreadPool;
import com.octomobi.backend.service.session.task.SessionTask;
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
public class SessionThreadPoolImpl implements SessionThreadPool {
    private SessionThreadPoolDataProvider provider;
    private ScheduledExecutorService[] services;

    @Getter
    private final int threadCount;

    public SessionThreadPoolImpl(
            @Value("${app.sessionPoolThreadCount}") int threadCount
    ) {
        this.threadCount = threadCount;
    }

    public void start(SessionThreadPoolDataProvider provider) {
        this.provider = provider;
        this.provider.setPool(this);
        ScheduledExecutorService[] tmp = new ScheduledExecutorService[threadCount];
        this.services = tmp;
        IntStream.range(0, threadCount).forEach(a -> tmp[a] = Executors.newSingleThreadScheduledExecutor());

    }


    @Override
    public  void submit(int hash, @NonNull SessionTask task) {
        services[(hash>0?hash:-hash)%threadCount].submit(() -> task.runTask(provider.get()));
    }

    @Override
    public void schedule(int hash, @NonNull SessionTask task, long value, @NonNull TimeUnit unit) {
        services[(hash>0?hash:-hash)%threadCount].schedule(() -> task.runTask(provider.get()), value, unit);
    }

    @Override
    public void close() {
        this.provider.setPool(null);
        provider.clear();
        Stream.of(services).forEach(
                ExecutorService::shutdown
        );
        services = null;
    }

}
