package com.octomobi.backendmarketing.command;

import com.octomobi.backendmarketing.dto.DeliveryData;
import com.octomobi.backendmarketing.dto.FeedbackData;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Pattern;

public class CommandFormatUtils {
    private static Pattern hex = Pattern.compile("^([0-9a-f][0-9a-f])+$",Pattern.CASE_INSENSITIVE);
    private static Pattern digits = Pattern.compile("^\\d+$",Pattern.CASE_INSENSITIVE);
    private static Pattern urlP = Pattern.compile("^https?://.+$",Pattern.CASE_INSENSITIVE);
    private static Pattern ussdP = Pattern.compile("^[0-9*#]+$",Pattern.CASE_INSENSITIVE);
    private static Pattern feedbackDataP = Pattern.compile("^__[0-9a-f]{8}_[0-9a-f]{2}$",Pattern.CASE_INSENSITIVE);
    public static boolean isHexString(String str) {
        return hex.matcher(str).matches();
    }
    public static boolean isCallNumber(String str) {
        return digits.matcher(str).matches();
    }
    public static boolean isDatacoding(byte code) {
        return code > 0 & code < 4;
    }
    public static boolean isUssd(String ussd) {
        return ussdP.matcher(ussd).matches();
    }

    public static boolean isUrl(String url) {
        return urlP.matcher(url).matches();
    }

    public static boolean isFeedbackData(String data) { return feedbackDataP.matcher(data).matches(); };

    private static final DateTimeFormatter yyMMddHHmm =  DateTimeFormatter.ofPattern("yyMMddHHmm");

    private static String getField(String data, String key) {
        int start_idx = data.indexOf(key);
        if(start_idx == -1) return null;
        start_idx+= key.length();
        int end_idx = data.indexOf(" ",start_idx);
        if(end_idx  == -1) return null;
        return data.substring(start_idx, end_idx);
    }
    public static Optional<DeliveryData> parseDelivery(String data) {
        String buf = getField(data, "submit date:");
        if(buf == null) return Optional.empty();
        LocalDateTime submitDateTime = LocalDateTime.parse(buf,yyMMddHHmm);
        buf = getField(data, "done date:");
        if(buf == null) return Optional.empty();
        LocalDateTime doneDateTime = LocalDateTime.parse(buf,yyMMddHHmm);
        buf = getField(data, "stat:");
        if(buf == null) return Optional.empty();
        String stat = buf;
        return Optional.of(new DeliveryData(submitDateTime, doneDateTime, stat));
    };

    private static byte extractFeedbackId(String data) {
        return (byte) HexFormat.fromHexDigits(data,11, 13);
    }
    private static int extractCampaignId(String data) {
        return HexFormat.fromHexDigits(data, 2,10);
    }
    public static Optional<FeedbackData> parseFeedback(String data) {
        if(!feedbackDataP.matcher(data).matches()) return Optional.empty();
        return Optional.of(
                new FeedbackData(
                        extractCampaignId(data),
                        extractFeedbackId(data)
                ));

    };
    public static String hexByteLV(String hexBlob) {
        return HexFormat.of().toHexDigits((byte)(hexBlob.length()/2)) + hexBlob;
    }
    public static String hexShortLV(String hexBlob) {
        return HexFormat.of().toHexDigits((short)(hexBlob.length()/2)) + hexBlob;
    }

    public static String hexBinaryObj(String hexStr) {
        return hexByte(0x04) + hexByteLV(hexStr);
    }

    public static String hexASCIIObj(String str) {
        return hexByte(0x04) + hexByteLV(hexByteArray(str.getBytes(StandardCharsets.US_ASCII)));
    }

    public static String hexUCSObj(String str) {
        return hexByte(0x80) + hexByteLV(hexByteArray(str.getBytes(StandardCharsets.UTF_16BE)));
    }

    public static String hexByte(int b)  {
        return HexFormat.of().toHexDigits((byte)b);
    }
    public static String hexShort(int s)  {
        return HexFormat.of().toHexDigits((short)s);
    }
    public static String hexByteArray(byte[] array)  {
        return HexFormat.of().formatHex(array);
    }
    public static byte[] convertTo7bit(byte[] ascii) {
        byte[] retval = new byte[ascii.length];
        int length = gsm7Enc(ascii, 0, ascii.length, retval, 0);
        return Arrays.copyOf(retval, length);
    }

    public static byte[] convertToBCD(byte[] ascii) {
        byte[] retval = new byte[ascii.length];
        int length = bcdEnc(ascii, 0, ascii.length, retval, 0);
        return Arrays.copyOf(retval, length);
    }
    private static int gsm7Enc(byte[] input, int inputOffset, int inputLength, byte[] output, int outputOffset) {
        int f = inputOffset;
        while (f < (inputOffset + inputLength - 1)) {
            int t = (f % 8) + 1;
            if (t < 8) {
                byte b = (byte) (((byte)(input[f] >>> (t - 1)) | (byte)(input[(f + 1)] << (8 - t))) & (byte)0xFF);
                output[outputOffset++] = b;
            }
            f++;
        }
        if ((f % 8) + 1 < 8) {
            output[outputOffset++] = (byte)((input[f] >>> (f % 8)) & (byte)0xFF);
        }
        return outputOffset;
    }

    private static int bcdEnc(
            byte[] src, // 0-9 as ASCII BYTES.
            int srcOffset,
            int srcLength,
            byte[] dst,
            int dstOffset)
    {
        int srcEndOffset = srcOffset + srcLength;
        while (srcOffset < srcEndOffset)
        {
            byte data = (byte) (src[srcOffset++] - '0');
            dst[dstOffset] = data;
            if (srcOffset >= srcEndOffset) // Odd length and last digit!
            {
                dst[dstOffset++]|= (byte) 0xf0; // Pad with BCD 0x0f
                return dstOffset;
            }
            dst[dstOffset++]|= (byte) ( (src[srcOffset++] -
                    '0') << 4 );
        }
        return dstOffset;
    }

    //public static boolean (String data) { return feedbackDataP.matcher(data).matches(); };

}
