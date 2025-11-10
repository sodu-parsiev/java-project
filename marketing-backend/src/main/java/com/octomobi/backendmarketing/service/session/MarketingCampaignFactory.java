package com.octomobi.backendmarketing.service.session;

import lombok.NonNull;

public interface MarketingCampaignFactory {

    /*
        Создает фасад  для конкретной компании - иницилизирует структуры в редисе или в памяти
        Может вызываться из разных потоков

     */
    MarketingCampaign create(
            int campaignId,  // id кампании
//            @NonNull String commandYaml, // yaml с комадами
 //           String tar,
            boolean isNew
    );
}
