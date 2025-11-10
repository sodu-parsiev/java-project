package com.octomobi.backendmarketing.command;

public interface AppletBytecodeGenerator {
    String generateForApplet(String descriptor, int campaignId);
    String generateForLegacyApplet(String descriptor);

}
