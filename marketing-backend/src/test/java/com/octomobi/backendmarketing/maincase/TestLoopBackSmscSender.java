package com.octomobi.backendmarketing.maincase;

import com.octomobi.backendmarketing.mq.SmscSender;
import com.octomobi.backendmarketing.mq.dto.SmsRequest;
import com.octomobi.backendmarketing.service.dispatcher.Dispatcher;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@RequiredArgsConstructor
@Slf4j
public class TestLoopBackSmscSender implements SmscSender {
    private final @NonNull Dispatcher dispatcher;
    private final ScheduledExecutorService pool = Executors.newSingleThreadScheduledExecutor();

    private final AtomicInteger counter = new AtomicInteger(0);
    private  String send;
    private  String recvFeedback;
    private  String recvDelivery;

    private String shortNumber;
    private String msisdn;
    private int delay;

    private final AtomicBoolean hasError = new AtomicBoolean(false);

    public void startWith(
            String shortNumber,
            String msisdn,
            String send,
            String feedback,
            String delivery,
            int delay
    ) {
        hasError.set(false);
        this.shortNumber = shortNumber;
        this.msisdn = msisdn;
        this.send = send;
        this.recvFeedback = feedback;
        this.recvDelivery = delivery;
        this.delay = delay;
        counter.set(0);
    }

    @Override
    public void send(@NonNull String topic, @NonNull SmsRequest request) {
        if(!msisdn.equals(request.msisdn())) {
            throw new IllegalArgumentException("wrong msisdn");
        }
        if(!shortNumber.equals(request.shortNumber())) {
            throw new IllegalArgumentException("wrong msisdn");
        }
        if(counter.get() > 1) {
            throw new IllegalArgumentException("wrong request");

        }
        if(!send.equals(request.data())) {
            throw new IllegalArgumentException("wrong request "+send+ " vs " + request.data());
        }
        if(hasError.get()) {
            throw new IllegalArgumentException("has error on dispatch");
        }
        pool.schedule(() -> {
            try {
                System.out.println("dispatch");
                dispatcher.dispatchSubmit(request.msisdn(), request.shortNumber(), recvFeedback);
                dispatcher.dispatchDelivery(
                        request.shortNumber(),
                        request.msisdn(),
                        "1",
                        "1",
                        LocalDateTime.MIN,
                        LocalDateTime.MIN,
                        "deliverd",
                        recvDelivery);
                counter.getAndIncrement();
            } catch (Exception e) {
                hasError.set(true);
                log.error("loopback tester runtime error", e);
            }
        }, delay, TimeUnit.MILLISECONDS);
    }

}
