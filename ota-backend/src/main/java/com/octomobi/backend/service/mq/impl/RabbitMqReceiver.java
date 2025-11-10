package com.octomobi.backend.service.mq.impl;

import com.octomobi.backend.service.dispatcher.Dispatcher;
import com.octomobi.backend.service.mq.Receiver;
import com.octomobi.backend.service.mq.dto.SmsResponse;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RabbitMqReceiver implements Receiver {

    private final @NonNull Dispatcher dispatcher;

    @RabbitListener(queues = "${app.receiveTopic}")
    @Override
    public void receive(@NonNull SmsResponse data) {
        System.out.println("Getting: " + data.getClass() + " -> " + data);
        if(data instanceof SmsResponse.Submit submit)  {
            dispatcher.dispatchSubmit(submit.getMsisdn(), submit.getShortNumber(), submit.getData());
        }

    }
}
