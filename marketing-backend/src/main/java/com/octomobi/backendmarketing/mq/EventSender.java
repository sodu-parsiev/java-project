package com.octomobi.backendmarketing.mq;

import com.octomobi.backendmarketing.dto.Event;
import lombok.NonNull;

public interface EventSender {
    void send(String topic, @NonNull Event event);
}
