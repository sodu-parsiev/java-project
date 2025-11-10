package com.pakskiy.smpp.client;

import com.cloudhopper.smpp.SmppSession;
import com.cloudhopper.smpp.pdu.EnquireLink;
import com.cloudhopper.smpp.pdu.EnquireLinkResp;
import com.cloudhopper.smpp.type.RecoverablePduException;
import com.cloudhopper.smpp.type.SmppChannelException;
import com.cloudhopper.smpp.type.SmppTimeoutException;
import com.cloudhopper.smpp.type.UnrecoverablePduException;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
public class ElinkTask {
//	private final ScheduledExecutorService scheduler;
//	private final Client client;
//
//	public ElinkTask(Client client, ScheduledExecutorService scheduler) {
//		this.client = client;
//		this.scheduler = scheduler;
//	}
//
//	public void start() {
//		scheduler.scheduleAtFixedRate(() -> {
//			if (client != null && client.isBound()) {
//				try {
//					log.info("Sending Enquire Link for client {}", client.getClientId());
//					EnquireLinkResp response = client.getSession().submit(new EnquireLink(), 5000);
//					log.info("Enquire Link response received: {}", response.getCommandStatus());
//				} catch (Exception e) {
//					log.error("Failed to send Enquire Link for client {}", client.getClientId(), e);
//				}
//			}
//		}, 30, 30, TimeUnit.SECONDS);
//	}
}