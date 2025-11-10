package com.octomobi.backendmarketing.maincase;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.octomobi.backendmarketing.dto.Event;
import com.octomobi.backendmarketing.mq.EventSender;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@RequiredArgsConstructor
public class TestEventCounterSender implements EventSender {
    private final ObjectMapper objectMapper;
    private final AtomicInteger counter = new AtomicInteger();


    public int getCounter() {
        return counter.get();
    }

    public void reset() {
        counter.set(0);
    }


    @Override
    @SneakyThrows
    public void send(String topic, @NonNull Event event) {
            String body = objectMapper.writeValueAsString(event);
            log.info("send feedback to {}, message = {}",topic, body);
            counter.incrementAndGet();
    }
}
