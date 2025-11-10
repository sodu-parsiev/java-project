package com.octomobi.backendmarketing.service.session.task;

import com.octomobi.backendmarketing.service.session.impl.ThreadPoolData;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@RequiredArgsConstructor
@Getter
@Slf4j
public abstract class CommonTask {
    private final @NonNull TaskData data;
    private ThreadPoolData threadPoolData;

    protected ThreadPoolData getThreadPoolData() {
        return threadPoolData;
    }



    public void runTask(@NonNull ThreadPoolData threadPoolData) {
        try {
            this.threadPoolData = threadPoolData;
            run();
        } catch (Exception e) {
            log.error("task error", e);
        } finally {
            this.threadPoolData = null;
        }

    }
    

    protected abstract void run();

}
