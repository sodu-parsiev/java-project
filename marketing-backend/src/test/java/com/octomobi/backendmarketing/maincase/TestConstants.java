package com.octomobi.backendmarketing.maincase;

import lombok.NonNull;


public class TestConstants {

    public static final @NonNull String MSISDN_1 = "8801617438453";
    public static final long START_COUNTER_1 =  0x00000000001003c0;
    public static final String EXPECTED_SEND = "02700000230d000000000400000000000000000000006401000654455354210a060532353031320c";

    public static final String RECEIVED_BUFFER_FEEDBACK = "5F5F30303030303036345F3043";
    public static final String RECEIVED_BUFFER_DELIVERY = "69643a30303134313962656334207375626d697420646174653a3235303531323138303520646f6e6520646174653a3235303531323138303520737461743a44454c49565244206572723a30303020746578743a027000006811152105000000003f3f3e3f433f3f";
    public static final int CAMPAIGN_ID_1  = 0x64;
    public static final String SHORT_NUMBER  = "3355";

    public static final String yamlFile = """
          - displaytext:
              text: "54455354210a"
          - sendfeedback:
              id: 12
              shortcode: "25012"
            """;


}
