package com.octomobi.backendmarketing.service.session.task.impl;

import com.octomobi.backendmarketing.dto.DeliveryData;
import com.octomobi.backendmarketing.service.session.task.CommonTask;
import com.octomobi.backendmarketing.service.session.task.TaskData;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;


@Slf4j
public class DeliveryTask extends CommonTask {

    private final @NonNull DeliveryData deliveryData;

    public DeliveryTask(
            @NonNull TaskData data,
            @NonNull DeliveryData deliveryData
    ) {
        super(data);
        this.deliveryData = deliveryData;
    }

    @Override
    protected void run() {
        getThreadPoolData().getSessionStorage().registerDelivery(
                getData().getCampaignId(),
                getData().getMsisdn(),
                getData().getShortNumber(),
                deliveryData.getSubmitDateTime(),
                deliveryData.getDoneDateTime(),
                deliveryData.getState(),
                getData().getApiKey()
        );
    }
}
