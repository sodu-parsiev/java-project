package com.octomobi.backend.service.session;


import com.octomobi.backend.dto.CommandDto;
import com.octomobi.backend.service.crypt.ScpAttributes;
import com.octomobi.backend.service.mq.Sender;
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
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@SpringBootTest(classes = Config.class)
@ActiveProfiles("test")
public class CampaignMainTest {
    private final CampaignFactory factory;
    private final TestLoopBackSender sender;

    public CampaignMainTest(
            @NonNull @Autowired CampaignFactory factory,
            @NonNull @Autowired Sender sender
    ) {
        this.factory = factory;
        this.sender = (TestLoopBackSender) sender;
    }

    @Test
    void loadAllContext() {
    }

    @SneakyThrows
    private SessionResultData singleSessionTest(
            Campaign campaign,
            String msisdn,
            long counter,
            ScpAttributes scp,
            List<String> commands,
            List<String> sendSms,
            List<String> recvSms,
            int delay
    ) {
        sender.startWith(sendSms, recvSms, delay);
        AtomicInteger cnt = new AtomicInteger(0);
        campaign.newSession(
                Blobs.SHORT_NUMBER,
                msisdn,
                counter,
                scp,
                commands.stream().map(b ->
                        new CommandDto(
                                cnt.incrementAndGet(),
                                b
                        )
                ).collect(Collectors.toCollection(ArrayList::new)),
                ""
        );

        Assertions.assertEquals(0, campaign.drainSessionResultTo(new ArrayList<>(), 100));
        Assertions.assertEquals(1, campaign.runningSessionCount());
        int ticks = 300;  // ten seconds delay
        while (ticks-- >= 0 && campaign.runningSessionCount() > 0) {
            Thread.sleep(100);
        }
        Assertions.assertEquals(0, campaign.runningSessionCount());
        Assertions.assertTrue(ticks >= 0, "timeout raised");
        List<SessionResultData> sr = new ArrayList<>();
        int resCount = campaign.drainSessionResultTo(sr, 100);
        Assertions.assertEquals(1, resCount);
        return Objects.requireNonNull(sr.get(0));
    }

    @Test
    void mainGoodCase() {
        //cntr 00001003c0
        Campaign campaign = factory.create(Blobs.CAMPAIGN_ID_1);
        SessionResultData sr = singleSessionTest(
                campaign,
                Blobs.MSISDN_1,
                Blobs.START_COUNTER_1,
                Blobs.SCP_1,
                Blobs.CMD_1,
                Blobs.SENDSMS_1,
                Blobs.RECVSMS_1,
                100
        );
        Assertions.assertEquals(SessionState.FINISHED_OK, sr.state());
        SessionResultData srw = singleSessionTest(
                campaign,
                Blobs.MSISDN_1,
                Blobs.START_COUNTER_1,
                Blobs.SCP_1,
                Blobs.CMD_1,
                Blobs.SENDSMS_1,
                Blobs.RECVSMS_1,
                100
        );
        System.out.println("end test 2");
        campaign.close();
        Assertions.assertEquals(SessionState.FINISHED_OK, srw.state());
    }

    @Test
    void registerDeregiser() {
        Campaign campaign = factory.create(Blobs.CAMPAIGN_ID_1 + 4);
        Assertions.assertNotNull(campaign);
        campaign.close();
        Campaign campaign2 = factory.create(Blobs.CAMPAIGN_ID_1 + 4);
        Assertions.assertNotNull(campaign2);
        campaign2.close();
    }

    @Test
    void unkownErrorInSendCase() {
        //cntr 00001003c0
        Campaign campaign = factory.create(Blobs.CAMPAIGN_ID_1 + 3);
        SessionResultData sr = singleSessionTest(
                campaign,
                Blobs.MSISDN_1,
                Blobs.START_COUNTER_1,
                Blobs.SCP_1.withSpi((short) 0x1251),
                Blobs.CMD_1,
                Blobs.SENDSMS_1,
                Blobs.RECVSMS_1,
                100
        );
        Assertions.assertEquals(SessionState.FINISHED_ERR_UNKNOWN, sr.state());
        campaign.close();
    }

    @Test
    void sameMsisdnStartSession() {
        Campaign campaign = factory.create(Blobs.CAMPAIGN_ID_1 + 2);
        Campaign campaign2 = factory.create(33);
        sender.startWith(Blobs.SENDSMS_1, Blobs.RECVSMS_1, 100);
        AtomicInteger cnt = new AtomicInteger(0);
        campaign.newSession(
                Blobs.SHORT_NUMBER,
                Blobs.MSISDN_1,
                cnt.getAndIncrement(),
                Blobs.SCP_1,
                Blobs.CMD_1.stream().map(b ->
                        new CommandDto(
                                cnt.incrementAndGet(),
                                b
                        )
                ).collect(Collectors.toCollection(ArrayList::new)),
                ""
        );
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            campaign2.newSession(
                   Blobs.SHORT_NUMBER,
                    Blobs.MSISDN_1,
                    cnt.getAndIncrement(),
                    Blobs.SCP_1,
                    Blobs.CMD_1.stream().map(b ->
                            new CommandDto(
                                    cnt.incrementAndGet(),
                                    b
                            )
                    ).collect(Collectors.toCollection(ArrayList::new)),
                    ""
            );
        });
        campaign.close();
        campaign2.close();
    }

    @Test
    @Disabled
    void timeout() {
        //cntr 00001003c0
        Campaign campaign = factory.create(Blobs.CAMPAIGN_ID_1 + 1);
        SessionResultData sr = singleSessionTest(
                campaign,
                Blobs.MSISDN_1,
                Blobs.START_COUNTER_1,
                Blobs.SCP_1,
                Blobs.CMD_1,
                Blobs.SENDSMS_1,
                Blobs.RECVSMS_1,
                300000
        );
        Assertions.assertEquals(SessionState.FINISHED_ERR_TIMEOUT, sr.state());
        campaign.close();
    }

}
