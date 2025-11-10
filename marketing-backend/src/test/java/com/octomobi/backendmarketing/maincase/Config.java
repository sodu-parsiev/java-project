package com.octomobi.backendmarketing.maincase;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.octomobi.backendmarketing.command.AppletBytecodeGenerator;
import com.octomobi.backendmarketing.command.AppletBytecodeGeneratorImpl;
import com.octomobi.backendmarketing.command.CommandDataAssembler;
import com.octomobi.backendmarketing.config.AppProperties;
import com.octomobi.backendmarketing.mq.EventSender;
import com.octomobi.backendmarketing.mq.SmscSender;
import com.octomobi.backendmarketing.service.dispatcher.Dispatcher;
import com.octomobi.backendmarketing.service.dispatcher.DispatcherImpl;
import com.octomobi.backendmarketing.service.session.MarketingCampaignFactory;
import com.octomobi.backendmarketing.service.session.PushTaskPool;
import com.octomobi.backendmarketing.service.session.impl.MarketingCampaignFactoryImpl;
import com.octomobi.backendmarketing.service.session.impl.PushTaskPoolDataProvider;
import com.octomobi.backendmarketing.service.session.impl.PushTaskPoolImpl;
import com.octomobi.backendmarketing.service.session.storage.Storage;
import com.octomobi.backendmarketing.service.session.storage.impl.MemStorage;
import lombok.NonNull;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

@Profile("utest")
@SpringBootConfiguration
public class Config {

    @Bean
    public MarketingCampaignFactory campaignFactory(
            PushTaskPool threadPool,
            Storage mem,
            CommandDataAssembler assembler
    ) {
        return new MarketingCampaignFactoryImpl(threadPool, mem, assembler);
    }

    @Bean
    public CommandDataAssembler commandDataAssembler(AppProperties props, AppletBytecodeGenerator generator) {
        return new CommandDataAssembler(props,generator);

    }


    @Bean
    public AppletBytecodeGenerator appletBytecodeGenerator() {
        return new AppletBytecodeGeneratorImpl();
    }

// FOR INTEGRATION TEST WITH REDIS
//    @Bean
//    public RedisConnectionFactory redisConnectionFactory() {
//        return new LettuceConnectionFactory("localhost",6377);
//
//    }

    @Bean
    public Storage memory() {
        return new MemStorage();
    }

    // FOR INTEGRATION TEST WITH REDIS
//    @Bean
//    public Storage redis(
//            ObjectMapper mapper,
//            RedisOperations<String, String> ro,
//            AppProperties properties) {
//        return new RedisStorage(ro, mapper, properties);
//    }

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }

// FOR INTEGRATION TEST WITH REDIS
//    @Bean
//    public RedisOperations<String, String> stringRedisTemplate(RedisConnectionFactory factory) {
//        RedisTemplate<String, String> template = new RedisTemplate<>();
//        template.setConnectionFactory(factory);
//        template.setValueSerializer(new StringRedisSerializer());
//        return template;
//    }

    @Bean
    public SmscSender sender(final @NonNull Dispatcher dispatcher) {
        return new TestLoopBackSmscSender(dispatcher);
    }

    @Bean
    public EventSender fender(ObjectMapper mapper) {
        return new TestEventCounterSender(mapper);
    }

    @Bean
    public Dispatcher dispatcher(
            AppProperties properties,
            PushTaskPool pool,
            Storage mem,
            EventSender sender
    ) {
        return new DispatcherImpl(properties, pool, mem, sender);
    }

    @Bean
    public ApplicationRunner runner(
            PushTaskPool pool,
            PushTaskPoolDataProvider provider

    ) {
        return args -> {
            pool.start(provider);
        };
    }


    @Bean
    public PushTaskPool threadPool(AppProperties properties) {
        return new PushTaskPoolImpl(properties.sessionPoolThreadCount());
    }

    @Bean
    public PushTaskPoolDataProvider provider(
            SmscSender sender,
            Storage mem,
            AppProperties props
    ) {
        return new PushTaskPoolDataProvider(sender, mem, props);
    }
    @Bean
    public AppProperties props() {
        return new AppProperties(
                8,
                2048,
                "sendTopic",
                "feedbackTopic",
                "receiveTopic",
                24
        );

    }

}
