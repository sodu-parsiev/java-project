package com.octomobi.backendmarketing.service.crypt;

public record SrpAttributes (
    int tar,  //only 3 last bytes used
    long cntr,  //only 5 last bytes used
    byte[] digest,
    byte sc
) {}
