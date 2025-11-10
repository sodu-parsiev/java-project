package com.octomobi.backendmarketing.service.session.task.impl;

import com.octomobi.backendmarketing.mq.SmscSender;
import com.octomobi.backendmarketing.mq.dto.SmsRequest;
import com.octomobi.backendmarketing.service.session.task.CommonTask;
import com.octomobi.backendmarketing.service.session.task.TaskData;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;


@Slf4j
public class SendTask extends CommonTask {

    private final @NonNull String correlationId;
    private final @NonNull List<String> hexSmsList;
    private final @NonNull String destinationTopic;

    public SendTask(
            @NonNull String correlationId,
            @NonNull TaskData data,
            @NonNull List<String> hexSmsList,
            @NonNull String destinationTopic

    ) {
        super(data);
        this.correlationId = correlationId;
        this.hexSmsList = hexSmsList;
        this.destinationTopic = destinationTopic;
    }

    @Override
    protected void run() {
        SmscSender sender = getThreadPoolData().getSender();
        getThreadPoolData().getSessionStorage().registerPush(getData().getCampaignId(), getData().getMsisdn(), getData().getShortNumber(), LocalDateTime.now(), correlationId, hexSmsList.size(),getData().getApiKey());
        hexSmsList.forEach( sms ->
                sender.send(destinationTopic,new SmsRequest(correlationId, getData().getShortNumber(),getData().getMsisdn(), sms))
        );
    }
}
