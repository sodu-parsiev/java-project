package com.octomobi.backend.service.mq;

import com.octomobi.backend.service.mq.dto.SmsResponse;
import lombok.NonNull;

public interface Receiver {
     void receive(@NonNull SmsResponse data);
}
