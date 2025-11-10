package com.octomobi.backendmarketing.service.session;

import com.octomobi.backendmarketing.service.session.impl.PushTaskPoolDataProvider;
import com.octomobi.backendmarketing.service.session.task.CommonTask;
import lombok.NonNull;

import java.util.concurrent.TimeUnit;

public interface PushTaskPool {
    void start(PushTaskPoolDataProvider provider);
    void submit(int hash, @NonNull CommonTask task);
    void schedule(int hash, @NonNull CommonTask task, long value, @NonNull TimeUnit unit);

    void close();
}
