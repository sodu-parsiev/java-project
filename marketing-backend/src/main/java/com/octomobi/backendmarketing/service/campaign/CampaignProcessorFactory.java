package com.octomobi.backendmarketing.service.campaign;

import com.octomobi.backendmarketing.command.CommandDataAssembler;
import com.octomobi.backendmarketing.model.CampaignEntity;
import com.octomobi.backendmarketing.repository.CampaignRepository;
import com.octomobi.backendmarketing.service.session.MarketingCampaign;
import com.octomobi.backendmarketing.service.session.MarketingCampaignFactory;
import org.springframework.stereotype.Service;

@Service
public class CampaignProcessorFactory {
    private final MarketingCampaignFactory marketingCampaignFactory;
    private final CampaignRepository campaignRepository;

    public CampaignProcessorFactory(MarketingCampaignFactory marketingCampaignFactory,
                                    CampaignRepository campaignRepository) {
        this.marketingCampaignFactory = marketingCampaignFactory;
        this.campaignRepository = campaignRepository;
    }

    public CampaignProcessor createProcessor(CampaignEntity campaignEntity, boolean isNew, CommandDataAssembler assembler) {
        MarketingCampaign mc = marketingCampaignFactory.create(campaignEntity.getId().intValue(), isNew);

        return switch (campaignEntity.getCampaignType()) {
            case STANDARD -> new StandardCampaignProcessor(campaignEntity, mc, campaignRepository, assembler);
            case TRIGGERED -> new TriggeredCampaignProcessor(campaignEntity, mc, campaignRepository, assembler);
            case SANDBOX -> new SandboxCampaignProcessor(campaignEntity, mc, campaignRepository, assembler);
        };
    }
}
