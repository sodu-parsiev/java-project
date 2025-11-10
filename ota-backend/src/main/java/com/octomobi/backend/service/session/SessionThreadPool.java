package com.octomobi.backend.service.session;

import com.octomobi.backend.service.session.impl.SessionThreadPoolDataProvider;
import com.octomobi.backend.service.session.task.SessionTask;
import lombok.NonNull;

import java.util.concurrent.TimeUnit;

public interface SessionThreadPool {
    void start(SessionThreadPoolDataProvider provider);
    void submit(int hash, @NonNull SessionTask task);
    void schedule(int hash, @NonNull SessionTask task, long value, @NonNull TimeUnit unit);

    void close();
}
