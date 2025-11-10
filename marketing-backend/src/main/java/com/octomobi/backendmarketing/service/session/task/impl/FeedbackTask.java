package com.octomobi.backendmarketing.service.session.task.impl;

import com.octomobi.backendmarketing.service.session.task.CommonTask;
import com.octomobi.backendmarketing.service.session.task.TaskData;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;



@Slf4j
public class FeedbackTask extends CommonTask {

    private final byte feedbackId;

    public FeedbackTask(
            @NonNull TaskData data,
            byte feedbackId
    ) {
        super(data);
        this.feedbackId = feedbackId;
    }

    @Override
    protected void run() {

        getThreadPoolData().getSessionStorage().registerFeedback(getData().getCampaignId(), getData().getMsisdn(), getData().getShortNumber(), feedbackId);

    }
}
