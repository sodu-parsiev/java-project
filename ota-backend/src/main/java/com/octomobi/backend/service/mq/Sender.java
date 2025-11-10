package com.octomobi.backend.service.mq;

import com.octomobi.backend.service.mq.dto.SmsRequest;
import lombok.NonNull;

public interface Sender {
    void send(String topic, @NonNull SmsRequest request);
}
