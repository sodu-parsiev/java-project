package com.pakskiy.smpp.service;

import com.cloudhopper.smpp.PduAsyncResponse;
import com.cloudhopper.smpp.SmppConstants;
import com.cloudhopper.smpp.impl.DefaultSmppSessionHandler;
import com.cloudhopper.smpp.pdu.DeliverSm;
import com.cloudhopper.smpp.pdu.PduRequest;
import com.cloudhopper.smpp.pdu.PduResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pakskiy.smpp.dto.MessageIdCorrelationRecord;
import com.pakskiy.smpp.dto.SmsResponse;
import com.pakskiy.smpp.repository.CorrelationRepository;
import com.pakskiy.smpp.util.Util;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class MySmppSessionHandler extends DefaultSmppSessionHandler {
    private final RabbitTemplate rabbitTemplate;
    private final String queueName;
    private final CorrelationRepository cache;
    private final ObjectMapper mapper;
    private static final DateTimeFormatter yyMMddHHmm =  DateTimeFormatter.ofPattern("yyMMddHHmm");


    private static String getField(String data, String key) {
        int start_idx = data.indexOf(key);
        if(start_idx == -1) return null;
        start_idx+= key.length();
        int end_idx = data.indexOf(" ",start_idx);
        if(end_idx  == -1) return null;
        return data.substring(start_idx, end_idx);
    }
    public  SmsResponse.Delivery parseDelivery(
            String shortNumber,
            String msisdn,
            byte[] data) {
        String dtas = new String(data, StandardCharsets.US_ASCII);
        String buf = getField(dtas, "id:");
        if(buf == null) throw new IllegalArgumentException("no id");
        String messageId = Util.normalizeHexNumber(buf);
        buf = getField(dtas, "submit date:");
        if(buf == null) throw new IllegalArgumentException("no submit date");
        LocalDateTime submitDateTime = LocalDateTime.parse(buf,yyMMddHHmm);
        buf = getField(dtas, "done date:");
        if(buf == null) throw new IllegalArgumentException("no done date");
        LocalDateTime doneDateTime = LocalDateTime.parse(buf,yyMMddHHmm);
        buf = getField(dtas, "stat:");
        if(buf == null) throw new IllegalArgumentException("no stat");
        String stat = buf;

        log.info("retrieve from mapping  with messageId {}", messageId);
        String correlationId = cache.findById(messageId).map(MessageIdCorrelationRecord::correlationId).orElse(null);
        log.info("retrieved correlationId from cache {}", correlationId);
        return SmsResponse.Delivery.builder()
                .shortNumber(shortNumber)
                .msisdn(msisdn)
                .correlationId(
                   correlationId)
        .messageId(messageId)
        .submitDateTime(submitDateTime)
        .doneDateTime(doneDateTime)
        .status(stat).originData(HexFormat.of().formatHex(data)).build();
    };
    @SneakyThrows
    private String  createMessage(DeliverSm dlr) {
            byte[] messageBytes = dlr.getShortMessage();
            String sourceAddr = dlr.getSourceAddress().getAddress(); //msisdn
            String destAddr = dlr.getDestAddress().getAddress(); //shortCode
            if((dlr.getEsmClass() & SmppConstants.ESM_CLASS_MT_SMSC_DELIVERY_RECEIPT) != 0) {
                return  mapper.writeValueAsString(
                        parseDelivery(destAddr, sourceAddr, messageBytes)
                );
            } else {
                return mapper.writeValueAsString(
                        SmsResponse.Submit.builder()
                        .shortNumber(destAddr)
                        .msisdn(sourceAddr)
                        .data(HexFormat.of().formatHex(messageBytes)).build());
            }
    }

    private void sendToRabbit(String response) {
        MessageProperties messageProperties = new MessageProperties();
        messageProperties.setContentType("application/json");
        messageProperties.setContentEncoding("UTF-8");

        Message rabbitMessage = new Message(response.getBytes(StandardCharsets.UTF_8), messageProperties);

        if (queueName == null || queueName.isBlank()) {
            log.warn("OUTPUT QUEUE NOT FOUND...SKIP THIS MESSAGE {}", rabbitMessage);
        } else {
            rabbitTemplate.convertAndSend(queueName, rabbitMessage);
            log.info("MESSAGE SENT [{}] {}", queueName, response);
        }

    }

    @Override
    public PduResponse firePduRequestReceived(PduRequest pduRequest) {
        log.info("RECEIVED PDU REQUEST [{}]: {}", queueName, pduRequest);
        if (pduRequest.isRequest() && pduRequest.getClass() == DeliverSm.class) {
            try {
                DeliverSm dlr = (DeliverSm) pduRequest;
                log.debug("FIND DELIVER_SM [{}]: {}", queueName, dlr);

                if (dlr.getDestAddress() != null && dlr.getSourceAddress() != null) {
                    String response = createMessage(dlr);
                    sendToRabbit(response);
                }
                return pduRequest.createResponse();
            } catch (Exception e) {
                log.error("ERROR HANDOFF DELIVER_SM " ,e);
            }
        }
        return super.firePduRequestReceived(pduRequest);
    }

    @Override
    public void fireExpectedPduResponseReceived(PduAsyncResponse pduAsyncResponse) {
        log.info("Received PduAsyncResponse: {}", pduAsyncResponse);
    }

    @Override
    public void fireChannelUnexpectedlyClosed() {
        log.warn("SMPP channel unexpectedly closed. Triggering reconnect...");
    }
}