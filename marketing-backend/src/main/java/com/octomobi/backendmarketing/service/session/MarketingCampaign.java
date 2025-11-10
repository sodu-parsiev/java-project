package com.octomobi.backendmarketing.service.session;

import com.octomobi.backendmarketing.dto.DeliveryEvent;
import lombok.NonNull;

import java.util.Collection;
import java.util.List;

/*
Фасад для взаимодействия с компанией
не многопоточный


 */
public interface MarketingCampaign {

    // отправка пуша - смски которая триггерит апплет
    void sendPush(
            @NonNull String shortNumber, // откуда
            @NonNull String msisdn, // куда
            String topicNames, // через какой топик
            List<String> hexSmsList,
            String apiKey
    );
    default void sendPush(
            @NonNull String shortNumber, // откуда
            @NonNull String msisdn, // куда
            String topicNames, // через какой топик
            List<String> hexSmsList
    ) {
        sendPush(shortNumber, msisdn, topicNames, hexSmsList, null);
    }

//    // количество отправленных пушей с начала созаания компании
//    int sentPushCount();
//
//    // количество подтверждений (feedback) в памяти - после вызова drain количество будет уменьшаться а при получении новых - увеличиваться
//    int getFeedbacksCount();

    int getEventsCount();

    // выгрузка подтверждений в коллекцию
    int drainEventsTo(Collection<DeliveryEvent> result, int limit);


    // закрытие структур в памяти - должна вызываться после того как будут выгружены все видбеки и отправлены все пуши getFeedbacksCount == 0
    void close();
}
