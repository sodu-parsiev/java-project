package com.pakskiy.smpp.service;

import com.aventrix.jnanoid.jnanoid.NanoIdUtils;
import com.cloudhopper.smpp.SmppBindType;
import com.cloudhopper.smpp.SmppConstants;
import com.cloudhopper.smpp.SmppSessionConfiguration;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pakskiy.smpp.client.Client;
import com.pakskiy.smpp.dto.ClientConfigDto;
import com.pakskiy.smpp.dto.ClientRequestDto;
import com.pakskiy.smpp.dto.ClientResponseDto;
import com.pakskiy.smpp.dto.SmppClientEntityDataDto;
import com.pakskiy.smpp.model.SmppClientEntity;
import com.pakskiy.smpp.repository.CorrelationRepository;
import com.pakskiy.smpp.repository.SmppClientRepository;
import jakarta.annotation.PreDestroy;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmppClientService {
    private final SmppClientRepository smppClientRepository;
    private final Map<String, Client> smppClientCache = new ConcurrentHashMap<>();
    private final ThreadPoolTaskExecutor executor;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final CorrelationRepository cache;

    @Transactional
    public ClientResponseDto createClient(ClientRequestDto dto) {
        try {
            String clientName = getClientName(dto.getSmscName());

            SmppClientEntity smppClientEntity = smppClientRepository.save(SmppClientEntity.builder()
                    .name(clientName)
                    .smscName(dto.getSmscName())
                    .bindType(SmppBindType.valueOf(dto.getBindType().name()))
                    .data(objectMapper.writeValueAsString(getClientEntityData(dto)))
                    .createdBy(dto.getCreatedBy())
                    .build());

            SmppSessionConfiguration config = getConfig(dto.toClientConfigDto(), clientName);
            Client client = getClient(config, dto.getIncomingQueue(), smppClientEntity.getId());
            MySmppSessionHandler sessionHandler = new MySmppSessionHandler(rabbitTemplate, dto.getOutgoingQueue(),cache, objectMapper);
            client.setSessionHandler(sessionHandler);

            smppClientCache.put(clientName, client);

            long clientId = smppClientEntity.getId();

            log.info("SMPP client [{}] with NAME {} created", clientId, clientName);

            start(clientName);

            log.info("SMPP client [{}] with NAME {} started", clientId, clientName);

            return smppClientEntity.toClientResponseDto();
        } catch (Exception e) {
            throw new IllegalArgumentException("SMPP client creation failed", e);
        }
    }

    public ClientResponseDto startClient(final long id) {
        SmppClientEntity smppClientEntity = smppClientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Client not found with id: " + id));

        try {
            String clientName = smppClientEntity.getName();
            SmppClientEntityDataDto dto = objectMapper.readValue(smppClientEntity.getData(), SmppClientEntityDataDto.class);
            SmppSessionConfiguration config = getConfig(dto.toClientConfigDto(smppClientEntity.getBindType()), clientName);
            Client client = getClient(config, dto.getIncomingQueue(), id);
            MySmppSessionHandler sessionHandler = new MySmppSessionHandler(rabbitTemplate, dto.getOutgoingQueue(),cache, objectMapper);
            client.setSessionHandler(sessionHandler);

            smppClientCache.put(clientName, client);

            long clientId = smppClientEntity.getId();

            start(clientName);

            log.info("SMPP client with ID {} and NAME {} started", clientId, clientName);
            return smppClientEntity.toClientResponseDto();
        } catch (Exception e) {
            log.error("SMPP client start failed", e);
            throw new IllegalArgumentException("SMPP client start failed", e);
        }
    }

    private void start(String clientName) {
        Client client = Optional.ofNullable(smppClientCache.get(clientName))
                .orElseThrow(() -> {
                    log.warn("SMPP client [{}] not found", clientName);
                    return new IllegalStateException("Client not found: " + clientName);
                });

        executor.setThreadNamePrefix("SMPP-CLIENT-" + clientName);
        executor.execute(client::start);
        log.info("SMPP client [{}] started", clientName);
        log.info("SMPP client with NAME {} started", clientName);
    }

    public void stopClient(final long id) {
        SmppClientEntity smppClientEntity = smppClientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Client not found with id: " + id));
        String clientName = smppClientEntity.getName();

        Client client = smppClientCache.remove(clientName);
        if (client != null) {
            client.stop();
            log.info("Stopped and removed client with ID {}", clientName);
        } else {
            log.warn("Client with ID {} not found.", clientName);
        }
    }

    @Transactional
    public void updateClient(ClientRequestDto dto) {
        try {
            long id = dto.getId();

            SmppClientEntity smppClientEntity = smppClientRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Client not found with id: " + id));

            stopClient(id);

            smppClientEntity.setSmscName(dto.getSmscName());
            smppClientEntity.setBindType(SmppBindType.valueOf(dto.getBindType().name()));
            smppClientEntity.setData(objectMapper.writeValueAsString(getClientEntityData(dto)));
            smppClientEntity.setUpdatedAt(LocalDateTime.now());
            smppClientRepository.save(smppClientEntity);

            //startClient(id);
        } catch (Exception e) {
            log.error("SMPP client update failed", e);
        }
    }

    @PreDestroy
    public void shutdownAll() {
        log.info("Shutting down all SMPP clients...");
        smppClientCache.values().forEach(Client::stop);
        smppClientCache.clear();
        executor.shutdown();
    }

    private Client getClient(SmppSessionConfiguration config, String inQueueName, final long id) {
        return new Client(config, rabbitTemplate, inQueueName, el -> stopClient(id), cache);
    }

    private SmppSessionConfiguration getConfig(ClientConfigDto dto, String clientName) {
        SmppSessionConfiguration config = new SmppSessionConfiguration();
        config.setHost(dto.getHost());
        config.setPort(dto.getPort());
        config.setSystemId(dto.getSystemId());
        config.setPassword(dto.getPassword());
        config.setType(SmppBindType.valueOf(dto.getBindType().name()));
        config.setConnectTimeout(dto.getConnectionTimeout());
        config.setRequestExpiryTimeout(dto.getRequestExpiryTimeout());
        config.setWindowSize(dto.getWindowSize());
        config.setName(clientName);
        config.setSystemType(dto.getSystemType());
        config.setBindTimeout(dto.getBindTimeout());
        config.setInterfaceVersion(SmppConstants.VERSION_3_4);
        config.setWriteTimeout(dto.getWriteTimeout());
        return config;
    }

    /*
        алгоритм: при создании нового клиента - INSERT и startClient()
        при удалении - просто удаляем из ConcurrentHashMap. Будем считать, что если клиент там есть, то он ACTIVE, если его там нет то STOPPED
        при апдейте - stopClient() => startClient() => updateRepository()
        т.е. поле статус не нужно в таблице
    */
    public List<ClientResponseDto> list(String smscName) {

        try {
            List<SmppClientEntity> smppClientEntityList;

            if (smscName == null) {
                smppClientEntityList = smppClientRepository.findAllByOrderBySmscNameAsc();
            } else {
                // Когда smscName != null, фильтруем по smscName и сортируем по createdAt
                smppClientEntityList = smppClientRepository.findBySmscNameOrderByCreatedAtAsc(smscName);
            }

            List<String> cacheKeys = smppClientCache.keySet().stream()
                    .filter(key -> smscName == null || key.startsWith(smscName + "-"))
                    .toList();

            Map<String, ClientResponseDto> resultMap = smppClientEntityList.stream()
                    .collect(Collectors.toMap(
                            SmppClientEntity::getName,
                            SmppClientEntity::toClientResponseDto
                    ));

            // Check clients in cache
            cacheKeys.forEach(key -> {
                resultMap.computeIfPresent(key, (k, dto) -> {
                    dto.setStatus("ACTIVE");
                    return dto;
                });

                if (!resultMap.containsKey(key)) {
                    resultMap.put(key, ClientResponseDto.builder()
                            .id(null)
                            .name(key)
                            .smscName(smscName)
                            .status("ACTIVE")
                            .build());
                }
            });

            resultMap.values().forEach(dto -> {
                if (!cacheKeys.contains(dto.getName())) {
                    dto.setStatus("INACTIVE");
                }
            });

            return new ArrayList<>(resultMap.values());
        } catch (Exception e) {
            log.error("SMPP client list failed", e);
            return Collections.emptyList();
        }
    }

    public List<ClientResponseDto> listByNames(List<String> names) {
        try {
            if (names == null || names.isEmpty()) {
                return Collections.emptyList();
            }

            // Get by name list
            List<SmppClientEntity> smppClientEntityList = smppClientRepository.findByNameIn(names);

            // Get active keys from cache
            Set<String> cacheKeys = smppClientCache.keySet();

            // Cast to DTO
            Map<String, ClientResponseDto> resultMap = smppClientEntityList.stream()
                    .collect(Collectors.toMap(
                            SmppClientEntity::getName,
                            SmppClientEntity::toClientResponseDto
                    ));

            // Set ACTIVE or INACTIVE
            names.forEach(name -> {
                boolean isActive = cacheKeys.stream().anyMatch(k -> k.endsWith("-" + name));

                if (resultMap.containsKey(name)) {
                    resultMap.get(name).setStatus(isActive ? "ACTIVE" : "INACTIVE");
                } else if (isActive) {
                    // Has in DB but not in cache
                    resultMap.put(name, ClientResponseDto.builder()
                            .id(null)
                            .name(name)
                            .smscName(null)
                            .status("INACTIVE")
                            .build());
                }
            });

            return new ArrayList<>(resultMap.values());
        } catch (Exception e) {
            log.error("SMPP client list by names failed", e);
            return Collections.emptyList();
        }
    }

    private String getClientName(String smscName) {
        char[] customAlphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789".toCharArray();
        SecureRandom random = new SecureRandom();
        int length = 10; // identification length
        String nanoid = NanoIdUtils.randomNanoId(random, customAlphabet, length);
        return smscName + "-" + nanoid;
    }

    private SmppClientEntityDataDto getClientEntityData(ClientRequestDto dto) {
        return SmppClientEntityDataDto.builder()
                .host(dto.getHost())
                .port(dto.getPort())
                .systemId(dto.getSystemId())
                .password(dto.getPassword())
                .connectionTimeout(dto.getConnectionTimeout())
                .windowSize(dto.getWindowSize())
                .systemType(dto.getSystemType())
                .bindTimeout(dto.getBindTimeout())
                .windowWaitTimeout(dto.getWindowWaitTimeout())
                .requestExpiryTimeout(dto.getRequestExpiryTimeout())
                .windowMonitorInterval(dto.getWindowMonitorInterval())
                .incomingQueue(dto.getIncomingQueue())
                .outgoingQueue(dto.getOutgoingQueue())
                .createdBy(dto.getCreatedBy())
                .writeTimeout(dto.getWriteTimeout())
                .build();
    }

    public ClientResponseDto getClientById(Long id) {
        SmppClientEntity smppClientEntity = smppClientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Client not found with id: " + id));

        String clientName = smppClientEntity.getName();

        ClientResponseDto clientResponseDto = smppClientEntity.toClientResponseDto();
        clientResponseDto.setStatus(smppClientCache.containsKey(clientName) ? "ACTIVE" : "INACTIVE");
        return clientResponseDto;
    }
}
