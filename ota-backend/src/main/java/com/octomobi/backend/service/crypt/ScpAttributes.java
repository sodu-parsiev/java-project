package com.octomobi.backend.service.crypt;


import lombok.With;

@With
public record ScpAttributes (
    short spi,
    byte kic,
    byte[] kicData,
    byte kid,
    byte[] kidData,
    int tar
) {}
