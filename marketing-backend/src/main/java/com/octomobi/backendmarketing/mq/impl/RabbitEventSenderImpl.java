package com.octomobi.backendmarketing.mq.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.octomobi.backendmarketing.dto.Event;
import com.octomobi.backendmarketing.mq.EventSender;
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
public class RabbitEventSenderImpl implements EventSender {
    private final ObjectMapper objectMapper;
    private final @NonNull RabbitTemplate template;

    @Override
    public void send(String topic, @NonNull Event event) {
        try {
            String body = objectMapper.writeValueAsString(event);
            MessageProperties messageProperties = new MessageProperties();
            messageProperties.setContentType("application/json");
            messageProperties.setContentEncoding("UTF-8");
            Message message = new Message(body.getBytes(StandardCharsets.UTF_8), messageProperties);
            template.convertAndSend(topic, message);
        } catch (Exception e) {
            log.error("Error sending event  by rabbit: {}", e.getMessage(), e);
        }

    }
}
