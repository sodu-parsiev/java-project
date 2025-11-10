package com.octomobi.backendmarketing.service.campaign;

public interface CampaignProcessor {
    void start(boolean isNew);
    void pause();
    void resume();
    void stop();
    void awaitTermination() throws InterruptedException;
    boolean isPaused();
}
