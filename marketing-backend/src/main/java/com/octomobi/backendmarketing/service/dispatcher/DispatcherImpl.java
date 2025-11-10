package com.octomobi.backendmarketing.service.dispatcher;


import com.octomobi.backendmarketing.command.CommandFormatUtils;
import com.octomobi.backendmarketing.config.AppProperties;
import com.octomobi.backendmarketing.dto.DeliveryData;
import com.octomobi.backendmarketing.dto.FeedbackData;
import com.octomobi.backendmarketing.dto.FeedbackEvent;
import com.octomobi.backendmarketing.mq.EventSender;
import com.octomobi.backendmarketing.service.session.PushTaskPool;
import com.octomobi.backendmarketing.service.session.storage.PushData;
import com.octomobi.backendmarketing.service.session.storage.Storage;
import com.octomobi.backendmarketing.service.session.task.TaskData;
import com.octomobi.backendmarketing.service.session.task.impl.DeliveryTask;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.antlr.v4.runtime.misc.NotNull;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;

@RequiredArgsConstructor
@Slf4j
@Service
public class DispatcherImpl implements Dispatcher {
    private final @NonNull AppProperties properties;
    private final @NotNull PushTaskPool pool;
    private final @NotNull Storage mem;
    private final @NotNull EventSender sender;

    @Override
    public void dispatchSubmit(
            @NonNull String msisdn,
            @NonNull String shortNumber,
            @NonNull String response) {
        String utf8data = new String(HexFormat.of().parseHex(response), StandardCharsets.US_ASCII);
        Optional<FeedbackData> feedbackData =  CommandFormatUtils.parseFeedback(utf8data);
        if(feedbackData.isPresent()) {
            feedbackData.ifPresent( fd -> {
                log.info("send  feedback  {} from {}", response, msisdn);
                sender.send(properties.restProcessingTopic(),new FeedbackEvent(fd.getCampaignId(), msisdn,fd.getFeedbackId()));
            });
        } else {
            log.warn("unknown message type msisdn={} message={}", msisdn, response);
        }
    }

    @Override
    public void dispatchDelivery(
            @NonNull String shortNumber,
            @NonNull String msisdn,
            String correlationId,
            @NonNull String messageId,
            @NonNull LocalDateTime submitDateTime,
            @NonNull LocalDateTime doneDateTime,
            @NonNull String status,
            @NonNull String data
    ) {
        Optional<PushData> optionalPushData = Optional.ofNullable(correlationId).flatMap(mem::getDecrementedPush);
        if(optionalPushData.isEmpty()) {
            log.warn("this delivery cannot be processed, cant find campaignId for correlation id {}", correlationId);
            return;
        }
        PushData pushData = optionalPushData.get();
        if(pushData.getDeliveryCounter() == 0) {
            log.info("submit delivery {} from {}", data, msisdn);
            pool.submit(
                    msisdn.hashCode(),
                    new DeliveryTask(
                            new TaskData(
                                    pushData.getCampaignId(),
                                    msisdn,
                                    shortNumber,
                                    pushData.getApiKey()
                            ), new DeliveryData(submitDateTime, doneDateTime, status)));
        } else {
            log.info("only part {} of  delivery {} from {} ", data, msisdn, pushData.getDeliveryCounter());
        }


    }


}
