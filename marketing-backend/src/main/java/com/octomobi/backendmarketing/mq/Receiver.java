package com.octomobi.backendmarketing.mq;

import com.octomobi.backendmarketing.mq.dto.SmsResponse;
import lombok.NonNull;

public interface Receiver {
     void receive(@NonNull SmsResponse data);
}
