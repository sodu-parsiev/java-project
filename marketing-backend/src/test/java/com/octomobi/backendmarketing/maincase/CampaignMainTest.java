package com.octomobi.backendmarketing.maincase;


import com.octomobi.backendmarketing.dto.DeliveryEvent;
import com.octomobi.backendmarketing.service.session.MarketingCampaign;
import com.octomobi.backendmarketing.service.session.MarketingCampaignFactory;
import lombok.NonNull;
import lombok.SneakyThrows;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;

@ActiveProfiles("utest")
@SpringBootTest(classes = Config.class)
class CampaignMainTest {

	private final MarketingCampaignFactory factory;
	private final TestLoopBackSmscSender smscSender;
	private final TestEventCounterSender eventSender;

	public CampaignMainTest(
			@NonNull @Autowired MarketingCampaignFactory factory,
			@NonNull @Autowired TestLoopBackSmscSender smscSender,
			@NonNull @Autowired TestEventCounterSender eventSender
	) {
		this.factory = factory;
		this.smscSender = smscSender;
		this.eventSender = eventSender;
	}



	@Test
	@SneakyThrows
	public void fullLifeCycle() {
//		MarketingCampaign campaign = factory.create(TestConstants.CAMPAIGN_ID_1,.yamlFile,"040000", true);
//		smscSender.startWith(TestConstants.SHORT_NUMBER,TestConstants.MSISDN_1, TestConstants.EXPECTED_SEND,TestConstants.RECEIVED_BUFFER_FEEDBACK,TestConstants.RECEIVED_BUFFER_DELIVERY,10);
//		campaign.sendPush(TestConstants.SHORT_NUMBER,TestConstants.MSISDN_1,"topic");
//		Assertions.assertEquals(0, campaign.drainEventsTo(new ArrayList<>(), 100));
//		int ticks = 300;  // ten seconds delay
//		while (ticks-- >= 0 && campaign.getEventsCount() == 0) {
//			System.out.println(ticks);
//			Thread.sleep(100);
//		}
//		Assertions.assertTrue(ticks >= 0, "timeout raised");
//		Thread.sleep(100);
//		Assertions.assertEquals(1, campaign.getEventsCount());
//		Assertions.assertEquals(1, eventSender.getCounter());
//		List<DeliveryEvent> sr = new ArrayList<>();
//		int resCount = campaign.drainEventsTo(sr, 100);
//		Assertions.assertEquals(1, sr.size());
//		Assertions.assertEquals(1, resCount);
//		DeliveryEvent event = sr.get(0);
//		Assertions.assertEquals(TestConstants.MSISDN_1,event.getMsisdn());
//		Assertions.assertEquals("2025-05-12T18:05",event.getPushSentDateTime().toString());
//		Assertions.assertEquals("2025-05-12T18:05",event.getReceivedDateTime().toString());
//		Assertions.assertEquals("DELIVRD",event.getDeliveryStatus());
//		campaign.close();
	}



}
