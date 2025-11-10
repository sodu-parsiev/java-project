package com.octomobi.backendmarketing.mq;

import com.octomobi.backendmarketing.mq.dto.SmsRequest;
import lombok.NonNull;

public interface SmscSender {
    void send(String topic, @NonNull SmsRequest request);
}
