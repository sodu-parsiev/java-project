package com.octomobi.backendmarketing.service.session.impl;

import com.octomobi.backendmarketing.command.CommandDataAssembler;
import com.octomobi.backendmarketing.service.session.MarketingCampaign;
import com.octomobi.backendmarketing.service.session.MarketingCampaignFactory;
import com.octomobi.backendmarketing.service.session.PushTaskPool;
import com.octomobi.backendmarketing.service.session.storage.Storage;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
public class MarketingCampaignFactoryImpl implements MarketingCampaignFactory {
    private final @NonNull PushTaskPool threadPool;
    private final @NonNull Storage storage;
    private final @NonNull CommandDataAssembler assembler;

    @Override
    public MarketingCampaign create(int campaignId, boolean isNew) {
     //   List<String> hexSmsList = assembler.createHexSmsList(commandYaml,campaignId, tar);
        //   MarketingCampaign instance = new MarketingCampaignImpl(campaignId, hexSmsList, threadPool, storage);
        MarketingCampaign instance = new MarketingCampaignImpl(campaignId, threadPool, storage);

        if(isNew) {
            storage.createCampaignData(campaignId);
        }
        return instance;
    }

}
