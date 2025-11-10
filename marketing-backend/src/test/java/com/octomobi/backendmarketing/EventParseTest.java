package com.octomobi.backendmarketing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.octomobi.backendmarketing.dto.DeliveryEvent;
import com.octomobi.backendmarketing.dto.Event;
import com.octomobi.backendmarketing.dto.FeedbackEvent;
import lombok.SneakyThrows;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;


class EventParseTest {

	@Test
	@SneakyThrows
	void parseTest() {
		ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
		DeliveryEvent deliveryEvent  = new DeliveryEvent(
				2345,
				"23452345",
				LocalDateTime.MIN,
				LocalDateTime.MIN,
				"deliverd",
				null
		);
		String deliveryStr = mapper.writeValueAsString(deliveryEvent);
		DeliveryEvent deliveryEvent1 = (DeliveryEvent) mapper.readValue(deliveryStr, Event.class);
		System.out.println(deliveryStr);
		Assertions.assertEquals(deliveryEvent.getMsisdn(), deliveryEvent1.getMsisdn());

		FeedbackEvent feedbackEvent  = new FeedbackEvent(
				2345,
				"23452345",
				(byte)4
		);

		String feedbackStr = mapper.writeValueAsString(feedbackEvent);
		FeedbackEvent feedbackEvent1 = (FeedbackEvent) mapper.readValue(feedbackStr, Event.class);
		System.out.println(feedbackStr);
		Assertions.assertEquals(feedbackEvent.getMsisdn(), deliveryEvent1.getMsisdn());


	}
}
