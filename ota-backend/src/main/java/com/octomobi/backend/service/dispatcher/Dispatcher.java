package com.octomobi.backend.service.dispatcher;

import lombok.NonNull;

public interface Dispatcher {

    void dispatchSubmit(@NonNull String msisdn, @NonNull String shortNumber, @NonNull String data);
}
