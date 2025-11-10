package com.octomobi.backendmarketing.mq.impl;

import com.octomobi.backendmarketing.mq.Receiver;
import com.octomobi.backendmarketing.mq.dto.SmsResponse;
import com.octomobi.backendmarketing.service.dispatcher.Dispatcher;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;


@Service
@RequiredArgsConstructor
@Slf4j
public class RabbitMqReceiver implements Receiver {

    private final @NonNull Dispatcher dispatcher;

    @RabbitListener(queues = "${app.receiveTopic}")
    @Override
    public void receive(@NonNull SmsResponse data) {
        log.info("recieve inbound data {}", data);

        if(data instanceof SmsResponse.Submit submit) {
            dispatcher.dispatchSubmit(submit.getMsisdn(),submit.getShortNumber(),submit.getData());
        } else if (data instanceof SmsResponse.Delivery delivery) {
            dispatcher.dispatchDelivery(
                    delivery.getShortNumber(),
                    delivery.getMsisdn(),
                    delivery.getCorrelationId(),
                    delivery.getMessageId(),
                    delivery.getSubmitDateTime(),
                    delivery.getDoneDateTime(),
                    delivery.getStatus(),
                    delivery.getOriginData()
            );


        } else throw new IllegalArgumentException("unknown type "+data.getClass());
    }
}
