package com.pakskiy.smpp.client;

import com.cloudhopper.smpp.SmppConstants;
import com.cloudhopper.smpp.SmppSession;
import com.cloudhopper.smpp.SmppSessionConfiguration;
import com.cloudhopper.smpp.impl.DefaultSmppClient;
import com.cloudhopper.smpp.pdu.EnquireLink;
import com.cloudhopper.smpp.pdu.EnquireLinkResp;
import com.cloudhopper.smpp.pdu.SubmitSm;
import com.cloudhopper.smpp.pdu.SubmitSmResp;
import com.cloudhopper.smpp.type.Address;
import com.cloudhopper.smpp.type.SmppChannelException;
import com.cloudhopper.smpp.type.SmppTimeoutException;
import com.cloudhopper.smpp.type.UnrecoverablePduException;
import com.cloudhopper.smpp.util.DaemonExecutors;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pakskiy.smpp.dto.MessageIdCorrelationRecord;
import com.pakskiy.smpp.dto.SmsRequest;
import com.pakskiy.smpp.repository.CorrelationRepository;
import com.pakskiy.smpp.service.MySmppSessionHandler;
import com.pakskiy.smpp.service.NotificationService;
import com.pakskiy.smpp.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

@Slf4j
public class Client {
    private final RabbitTemplate rabbitTemplate;
    private final String queueName;
    private final Map<String, AtomicLong> messageCounters = new ConcurrentHashMap<>();
    private final SmppSessionConfiguration config;
    private SmppSession session;
    private MySmppSessionHandler sessionHandler;
    private ScheduledExecutorService scheduler;
    private ExecutorService messageProcessingExecutor;
    private CorrelationRepository correlationCache;
    private int reconnectAttempts = 0;
    private final int maxReconnectAttempts = 5;
    private int rabbitReconnectAttempts = 0;
    private final static int maxRabbitReconnectAttempts = 5;
    private final BlockingQueue<SmsRequest> messageQueue = new LinkedBlockingQueue<>();
    private final Consumer<String> onStopCallback;

    public Client(SmppSessionConfiguration config, RabbitTemplate rabbitTemplate, String queueName, Consumer<String> onStopCallback, CorrelationRepository correlationCache) {
        this.config = config;
        this.rabbitTemplate = rabbitTemplate;
        this.queueName = queueName;
        this.onStopCallback = onStopCallback;
        this.correlationCache = correlationCache;
    }

    public void setSessionHandler(MySmppSessionHandler sessionHandler) {
        this.sessionHandler = sessionHandler;
        this.scheduler = Executors.newScheduledThreadPool(2, new NamedThreadFactory("SMPP-CLIENT-" + this.config.getSystemId()));
        this.messageProcessingExecutor = new ThreadPoolExecutor(
                Runtime.getRuntime().availableProcessors()+2,
                Math.max(config.getWindowSize(), Runtime.getRuntime().availableProcessors()) +2,
                15,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>()
        );
    }

    public void start() {
        connect();
        runEnquireLinkTask();
        runRebindTask();
        runTransmitterTask();
    }

    public void connect() {
        try {
            // Connect to SMSC
            session = establishSession();
            log.info("Client {} connected to SMSC", config.getSystemId());
            reconnectAttempts = 0; // reset attempts
        } catch (Exception e) {
            log.error("Failed to connect to SMSC, attempt {}", reconnectAttempts, e);
            scheduleReconnect();
        }
    }

    private SmppSession establishSession() throws SmppTimeoutException, UnrecoverablePduException, SmppChannelException, InterruptedException {
        DefaultSmppClient smppClient = new DefaultSmppClient(DaemonExecutors.newCachedDaemonThreadPool(),Runtime.getRuntime().availableProcessors(),Executors.newSingleThreadScheduledExecutor());
        session = smppClient.bind(config, sessionHandler);
        log.info("Successfully bound SMPP session for client {}", config.getSystemId());
        return session;
    }

    private void scheduleReconnect() {
        if (reconnectAttempts < maxReconnectAttempts) {
            reconnectAttempts++;
            long delay = (long) Math.pow(2, reconnectAttempts);
            log.info("Reconnecting in {} seconds...", delay);
            scheduler.schedule(this::connect, delay, TimeUnit.SECONDS);
        } else {
            log.error("Max reconnect attempts reached, notifying admin");
            NotificationService.send("Failed to reconnect after " + maxReconnectAttempts + " attempts");
        }
    }

    public void stop() {
        log.info("Stopping client {}", config.getSystemId());
        if (session != null) {
            try {
                session.unbind(5000);
                log.info("Unbind response received:");
                session.destroy();
            } catch (Exception e) {
                log.error("Error during unbind", e);
            }
        }
        scheduler.shutdownNow();
        messageProcessingExecutor.shutdownNow();
        if (onStopCallback != null) {
            onStopCallback.accept(config.getSystemId());
        }
        log.info("Client {} stopped", config.getSystemId());
    }

    private void runEnquireLinkTask() {
        scheduler.scheduleAtFixedRate(() -> {
            if (session != null && session.isBound()) {
                try {
                    log.info("Sending Enquire Link...");
                    EnquireLink enquireLink = new EnquireLink();
                    EnquireLinkResp response = session.enquireLink(enquireLink, 5000);
                    log.info("Received Enquire Link response: {}", response);
                } catch (Exception e) {
                    log.error("Failed to send Enquire Link", e);
                }
            } else {
                log.warn("Session is not bound, skipping Enquire Link.");
            }
        }, 30, 30, TimeUnit.SECONDS);
    }

    public void runRebindTask() {
        if (reconnectAttempts < maxReconnectAttempts) {
            reconnectAttempts++;
            long delay = (long) Math.pow(2, reconnectAttempts);

            log.info("Attempting to rebind in {} seconds... (Attempt {}/{})", delay, reconnectAttempts, maxReconnectAttempts);

            scheduler.schedule(() -> {
                try {
                    if (session == null || !session.isBound()) {
                        connect();
                        if (session != null && session.isBound()) {
                            log.info("Rebind successful!");
                            NotificationService.send("SMPP client reconnected successfully.");
                            reconnectAttempts = 0; // reset attempts after success connect
                            return;
                        }
                    } else {
                        log.info("Session is already bound, skipping rebind.");
                        reconnectAttempts = 0;
                        return;
                    }
                } catch (Exception e) {
                    log.error("Rebind attempt {}/{} failed", reconnectAttempts, maxReconnectAttempts, e);
                }
                runRebindTask(); // retry attempt
            }, delay, TimeUnit.SECONDS);
        } else {
            log.error("Max rebind attempts reached, notifying admin");
            NotificationService.send("SMPP client failed to reconnect after " + maxReconnectAttempts + " attempts");
            stop();
        }
    }

    private void runTransmitterTask() {
        messageProcessingExecutor.submit(() -> {
            try {
                while (!Thread.currentThread().isInterrupted()) {

                    final SmsRequest request = messageQueue.take(); // Блокирует, если сообщений нет

                    while(!Thread.currentThread().isInterrupted()) {
                        try {
                            messageProcessingExecutor.submit(() -> {
                                try {
                                    SubmitSm submitSm = createSubmitSm(request);
                                    SubmitSmResp resp = session.submit(submitSm, 5000);
                                    String messageId = Util.normalizeHexNumber(resp.getMessageId());
                                    correlationCache.save(new MessageIdCorrelationRecord(messageId, request.correlationId()));
                                    log.info("saved mapping {} to {}", messageId, request.correlationId());
                                    messageCounters.computeIfAbsent(getClientId(), k -> new AtomicLong()).incrementAndGet();
                                    log.info("Message sent to SMSC: {}", request);

                                } catch (InterruptedException e) {
                                    Thread.currentThread().interrupt();
                                    log.warn("Transmitter task interrupted");
                                } catch (Exception e) {
                                    log.error("Error sending message to SMSC", e);
                                }
                            });
                            break;
                        } catch (RejectedExecutionException e) {
                            log.warn("thread pool is busy", e);
                        }
                    }
                }
            } catch (Exception e) {
                log.error("Error in dispatching sent thread SMSC", e);
            }
        });

        // extend thread for RabbitMQ
        messageProcessingExecutor.submit(this::listenToRabbitMQ);
    }

    private void listenToRabbitMQ() {
        while (!Thread.currentThread().isInterrupted() && !scheduler.isShutdown()) {
            try {
                Message message = rabbitTemplate.receive(queueName, 10000);
                if (message != null) {
                    log.info("RABBITMQ INCOMING MESSAGE [{}]: {}", config.getName(), message);
                    String body = new String(message.getBody(), StandardCharsets.UTF_8);
                    try {
                        ObjectMapper objectMapper = new ObjectMapper();
                        SmsRequest request = objectMapper.readValue(body, SmsRequest.class);
                        messageQueue.put(request);
                        log.info("PUT MESSAGE [{}]: {}", config.getName(), request);
                        rabbitReconnectAttempts = 0; // reset attempts after success connect
                    } catch (Exception e) {
                        log.error("CAN'T PARSE MESSAGE: {} \n{}", body, e.getMessage(), e);
                    }
                } else {
                    log.warn("NO MESSAGE...WAITING [{}]", config.getName());
                }

//                InputMessageDto request = (InputMessageDto) rabbitTemplate.receiveAndConvert(queueName, 2000);
//                if (request != null) {
//                    messageQueue.put(request);
//                    rabbitReconnectAttempts = 0; // reset attempts after success connect
//                }
            } catch (AmqpException e) {
                log.error("RabbitMQ connection error, attempt {}/{}", rabbitReconnectAttempts, maxRabbitReconnectAttempts, e);
                if (++rabbitReconnectAttempts >= maxRabbitReconnectAttempts) {
                    log.error("Max RabbitMQ reconnect attempts reached, notifying admin");
                    NotificationService.send("Failed to connect to RabbitMQ after " + maxRabbitReconnectAttempts + " attempts");
                    stop();
                    return;
                }
                try {
                    Thread.sleep((long) Math.pow(2, rabbitReconnectAttempts) * 1000); // exponential delay
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    log.warn("RabbitMQ listener interrupted");
                    return;
                }
            }
        }
    }

    private SubmitSm createSubmitSm(SmsRequest request) throws Exception {
        SubmitSm submitSm = new SubmitSm();
        submitSm.setSourceAddress(new Address(SmppConstants.TON_UNKNOWN, SmppConstants.NPI_ISDN, request.shortNumber()));
        submitSm.setDestAddress(new Address((byte) 0x01, (byte) 0x01, request.msisdn()));
        submitSm.setProtocolId((byte) 0x7F);
        submitSm.setDataCoding((byte) 0xF6);
        submitSm.setEsmClass(SmppConstants.ESM_CLASS_UDHI_MASK);
        byte[] msg = HexFormat.of().parseHex(request.data());
        submitSm.setShortMessage(msg);
        submitSm.setRegisteredDelivery((byte)1);
        return submitSm;
    }

    public String getClientId() {
        return config.getSystemId();
    }

    private static class NamedThreadFactory implements ThreadFactory {
        private final AtomicInteger threadNumber = new AtomicInteger(1);
        private final String namePrefix;

        public NamedThreadFactory(String namePrefix) {
            this.namePrefix = namePrefix;
        }

        @Override
        public Thread newThread(Runnable r) {
            Thread thread = new Thread(r, namePrefix + "-" + threadNumber.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        }
    }
}