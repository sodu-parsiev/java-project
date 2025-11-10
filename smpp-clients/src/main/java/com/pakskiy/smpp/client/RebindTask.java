package com.pakskiy.smpp.client;

import com.cloudhopper.smpp.SmppClient;
import com.cloudhopper.smpp.SmppSession;
import com.cloudhopper.smpp.type.SmppBindException;
import com.cloudhopper.smpp.type.SmppChannelException;
import com.cloudhopper.smpp.type.SmppTimeoutException;
import com.cloudhopper.smpp.type.UnrecoverablePduException;
import com.pakskiy.smpp.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
public class RebindTask {
//	private final Client client;
//	private final ScheduledExecutorService scheduler;
//	private int retryCount = 0;
//	private final int maxRetries = 5;
//
//	public RebindTask(Client client, ScheduledExecutorService scheduler) {
//		this.client = client;
//		this.scheduler = scheduler;
//	}
//
//	public void start() {
//		scheduler.schedule(this::attemptReconnect, 5, TimeUnit.SECONDS);
//	}
//
//	private void attemptReconnect() {
//		if (retryCount < maxRetries) {
//			retryCount++;
//			log.warn("Attempting to reconnect client {} (attempt {}/{})", client.getClientId(), retryCount, maxRetries);
//			client.connect();
//
//			if (client.isConnected()) {
//				log.info("Client {} successfully reconnected!", client.getClientId());
//				retryCount = 0;
//				return;
//			}
//
//			long delay = (long) Math.pow(2, retryCount); // экспоненциальная задержка
//			scheduler.schedule(this::attemptReconnect, delay, TimeUnit.SECONDS);
//		} else {
//			log.error("Max reconnect attempts reached for client {}!", client.getClientId());
//			NotificationService.send("Client " + client.getClientId() + " failed to reconnect after " + maxRetries + " attempts.");
//		}
//	}
}