package com.octomobi.backend.service.session;

public enum SessionState {
    STARTED,
    FINISHED_OK,
    FINISHED_ERR_INVALID_SW,
    FINISHED_ERR_INVALID_SC,
    FINISHED_ERR_INVALID_CNTR,
    FINISHED_ERR_TIMEOUT,
    FINISHED_ERR_UNKNOWN,
}
