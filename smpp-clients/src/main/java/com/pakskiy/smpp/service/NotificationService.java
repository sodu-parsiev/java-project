package com.pakskiy.smpp.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
public class NotificationService {
    public static void send(String message) {
        log.warn("ADMIN NOTIFICATION: {}", message);
        // Тут можно добавить отправку email, SMS или пуш-уведомления
    }
}
