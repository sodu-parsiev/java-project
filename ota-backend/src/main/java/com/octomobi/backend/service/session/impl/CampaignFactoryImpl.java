package com.octomobi.backend.service.session.impl;

import com.octomobi.backend.service.session.Campaign;
import com.octomobi.backend.service.session.CampaignFactory;
import com.octomobi.backend.service.session.SessionThreadPool;
import com.octomobi.backend.service.session.storage.Storage;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;


@Service
@RequiredArgsConstructor
public class CampaignFactoryImpl implements CampaignFactory {
    private final @NonNull SessionThreadPool threadPool;
    private final @NonNull Storage mem;

    @Override
    public Campaign create(int campaignId) {
        return new CampaignImpl(campaignId, threadPool, mem);
    }
}
