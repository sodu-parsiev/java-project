package com.octomobi.backend.service.session;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.octomobi.backend.config.AppProperties;
import com.octomobi.backend.service.dispatcher.Dispatcher;
import com.octomobi.backend.service.dispatcher.impl.DispatcherImpl;
import com.octomobi.backend.service.session.storage.Storage;
import com.octomobi.backend.service.session.storage.impl.MemoryStorage;
import com.octomobi.backend.service.mq.Sender;
import com.octomobi.backend.service.session.impl.CampaignFactoryImpl;
import com.octomobi.backend.service.session.impl.SessionThreadPoolDataProvider;
import com.octomobi.backend.service.session.impl.SessionThreadPoolImpl;
import com.octomobi.backend.service.session.storage.impl.RedisStorage;
import lombok.NonNull;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.repository.configuration.EnableRedisRepositories;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Profile("test")
@SpringBootConfiguration
public class Config {

    @Bean
    public CampaignFactory campaignFactory(
            SessionThreadPool sessionThreadPool,
            Storage mem
    ) {
        return new CampaignFactoryImpl(sessionThreadPool, mem);
    }


    @Bean
    public RedisConnectionFactory redisConnectionFactory() {
        return new LettuceConnectionFactory();

    }

    @Bean
    public Storage memory(RedisOperations<String,String> ops, ObjectMapper mapper) {
        return new MemoryStorage();
    }

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }


    @Bean
    public RedisOperations<String, String> stringRedisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, String> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setValueSerializer(new StringRedisSerializer());
        return template;
    }

    @Bean
    public Sender sender(final @NonNull Dispatcher dispatcher) {
        return new TestLoopBackSender(dispatcher);
    }

    @Bean
    public Dispatcher dispatcher(
            SessionThreadPool pool,
            Storage mem
    ) {
        return new DispatcherImpl(pool, mem);
    }

    @Bean
    public ApplicationRunner runner(
            SessionThreadPool pool,
            SessionThreadPoolDataProvider provider
    ) {
        return args -> {
            pool.start(provider);

        };
    }


    @Bean
    public SessionThreadPool threadPool() {
        return new SessionThreadPoolImpl(8);
    }

    @Bean
    public SessionThreadPoolDataProvider provider(
            Sender sender,
            Storage mem,
            AppProperties props
    ) {
        return new SessionThreadPoolDataProvider( sender, mem, props);
    }
    @Bean
    public AppProperties props() {
        return new AppProperties(
                8,
                2048,
               5,
                "sendTopic",
                "receiveTopic"
        );

    }

}
