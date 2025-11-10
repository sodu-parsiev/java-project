package com.octomobi.backend.service.session;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;


@RequiredArgsConstructor
@Slf4j
public class CampaignDescriptor {
    public final int campaignId;
    public final AtomicInteger running = new AtomicInteger(0);
    public final ConcurrentLinkedQueue<SessionResultData> results = new ConcurrentLinkedQueue<>();

}
