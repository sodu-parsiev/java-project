package com.octomobi.backend.service.session;

import com.octomobi.backend.service.dispatcher.Dispatcher;
import com.octomobi.backend.service.mq.Sender;
import com.octomobi.backend.service.mq.dto.SmsRequest;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@RequiredArgsConstructor
@Slf4j
public class TestLoopBackSender implements Sender {
    private final @NonNull Dispatcher dispatcher;
    private final ScheduledExecutorService pool = Executors.newSingleThreadScheduledExecutor();

    private final AtomicInteger counter = new AtomicInteger(0);
    private  List<String> send;
    private  List<String> recv;
    private int delay;

    private final AtomicBoolean hasError = new AtomicBoolean(false);

    public void startWith(
            List<String> send,
            List<String> recv,
            int delay
    ) {
        hasError.set(false);
        this.send = send;
        this.recv = recv;
        this.delay = delay;
        counter.set(0);
    }

    @Override
    public void send(@NonNull String topic, @NonNull SmsRequest request) {
        if(!Blobs.MSISDN_1.equals(request.msisdn())) {
            throw new IllegalArgumentException("wrong msisdn");
        }
        if(!send.get(counter.get()).equals(request.data())) {
            throw new IllegalArgumentException("wrong request");

        }
        if(hasError.get()) {
            throw new IllegalArgumentException("has error on dispatch");
        }
        pool.schedule(() -> {
            try {
                dispatcher.dispatchSubmit(request.msisdn(), request.shortNumber(), recv.get(counter.getAndIncrement()));
            } catch (Exception e) {
                hasError.set(true);
                log.error("loopback tester runtime error", e);
            }
        }, delay, TimeUnit.MILLISECONDS);
    }
}
