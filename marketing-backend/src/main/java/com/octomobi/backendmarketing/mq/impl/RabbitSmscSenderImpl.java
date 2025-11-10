package com.octomobi.backendmarketing.mq.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.octomobi.backendmarketing.mq.SmscSender;
import com.octomobi.backendmarketing.mq.dto.SmsRequest;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Slf4j
@Service
@RequiredArgsConstructor
public class RabbitSmscSenderImpl implements SmscSender {
    private final ObjectMapper objectMapper;
    private final @NonNull RabbitTemplate template;
    //private final AppProperties props;
    @Override
    public void send(@NonNull String topic, @NonNull SmsRequest request) {
        try {
            String body = objectMapper.writeValueAsString(request);
            MessageProperties messageProperties = new MessageProperties();
            messageProperties.setContentType("application/json");
            messageProperties.setContentEncoding("UTF-8");
            Message message = new Message(body.getBytes(StandardCharsets.UTF_8), messageProperties);
            log.info("send request {} to {}",request, topic);
            template.convertAndSend(topic, message);
        }catch (Exception e) {
            log.error("Error sending sms request by rabbit: {}", e.getMessage(), e);
        }
    }
}
