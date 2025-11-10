package com.octomobi.backendmarketing.model;

public enum CampaignStatus {
    SCHEDULED,      // => RUNNING
    RUNNING,        // => EMERGENCY_PAUSED
    AWAITING_PAUSE, // => PAUSED
    PAUSED,
    EMERGENCY_PAUSED,
    STOPPING,       // => STOPPED
    STOPPED,
    FINISHING,      // => FINISHED
    FINISHED,
    FINALIZING,
    FINALIZED;
}
