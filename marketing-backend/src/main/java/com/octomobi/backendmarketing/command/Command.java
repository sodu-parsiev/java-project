package com.octomobi.backendmarketing.command;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.*;
import lombok.extern.jackson.Jacksonized;

import java.nio.charset.StandardCharsets;
import java.util.*;

import static com.octomobi.backendmarketing.command.CommandFormatUtils.*;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.WRAPPER_OBJECT)
@JsonSubTypes(value = {
        @JsonSubTypes.Type(value = Command.SmsCommand.class, name = "sendsms"),
        @JsonSubTypes.Type(value = Command.SendUssdCoummand.class, name = "sendussd"),
        @JsonSubTypes.Type(value = Command.SetupCallCoummand.class, name = "setupcall"),
        @JsonSubTypes.Type(value = Command.OpenUrlCommand.class, name = "openurl"),
        @JsonSubTypes.Type(value = Command.SendFeedback.class, name = "sendfeedback"),
        @JsonSubTypes.Type(value = Command.DisplayTextCommand.class, name = "displaytext") })

public abstract class Command {
    public abstract String generateForNewApplet();
    public abstract List<String> generateTlvParamsForLegacy();

    public abstract String generateCommandForLegacy(List<Integer> tlvIndexes);


    @Getter
    @Builder
    @Jacksonized
    static class DisplayTextCommand extends Command {
        private final @NonNull String text;

        @Override
        public String generateForNewApplet() {
            StringBuilder builder = new StringBuilder();
            builder.append(hexByte( 0x01));
            byte[] utf16 = text.getBytes(StandardCharsets.UTF_16BE);
            builder.append(hexShort(utf16.length));
            builder.append(hexByteArray(utf16));
            return builder.toString();
        }

        @Override
        public List<String> generateTlvParamsForLegacy() {
            return List.of(hexUCSObj(text));
        }

        @Override
        public String  generateCommandForLegacy(List<Integer> tlvIndexes) {
            return hexByte(0x62)+hexByte(tlvIndexes.get(0));
        }


    }

    @Getter
    @Builder
    @Jacksonized
    static class SmsCommand extends Command {
        private final @NonNull String shortcode;
        private final byte datacoding;
        private final @NonNull String text;



        @Override
        public String generateForNewApplet() {
            if(!CommandFormatUtils.isCallNumber(shortcode)) {
                throw new IllegalArgumentException("not short number  "+shortcode);
            }
            if(!CommandFormatUtils.isDatacoding(datacoding)) {
                throw new IllegalArgumentException("not datacoding "+datacoding);
            }
            byte[] sendbuffer = switch (datacoding) {
                case 0x01 -> text.getBytes(StandardCharsets.US_ASCII);
                case 0x02 -> convertTo7bit(text.getBytes(StandardCharsets.US_ASCII));
                case 0x03 -> text.getBytes(StandardCharsets.UTF_16BE);
                default -> throw new IllegalArgumentException("unknown datacoding "+datacoding);
            };
            StringBuilder builder = new StringBuilder();
            builder.append(hexByte(0x02));
            builder.append(hexByteLV(hexByteArray(shortcode.getBytes(StandardCharsets.US_ASCII))));
            builder.append(hexByte(datacoding));
            builder.append(hexShortLV(hexByteArray(sendbuffer)));
            return builder.toString();
        }

        @Override
        public List<String> generateTlvParamsForLegacy() {
            if(!CommandFormatUtils.isCallNumber(shortcode)) {
                throw new IllegalArgumentException("not short number  "+shortcode);
            }
            if(!CommandFormatUtils.isDatacoding(datacoding)) {
                throw new IllegalArgumentException("not datacoding "+datacoding);
            }
            byte[] shortNumber = shortcode.getBytes(StandardCharsets.US_ASCII);
            byte[] codedShortNumber = convertToBCD(shortNumber);
            String shortCodeTlv = hexBinaryObj(hexByte(shortNumber.length)+hexByte(0x81)+hexByteArray(codedShortNumber));

            String messgeTlv = switch (datacoding) {
                case 0x01 -> hexASCIIObj(text);
                case 0x02 -> throw new IllegalArgumentException("not implemeted for 7bit datacoding ");
                case 0x03 -> hexUCSObj(text);
                default -> throw new IllegalArgumentException("unknown datacoding "+datacoding);
            };
            return List.of(shortCodeTlv,messgeTlv);
        }

        @Override
        public String  generateCommandForLegacy(List<Integer> tlvIndexes) {
            StringBuilder builder = new StringBuilder();
            byte coding = switch (datacoding) {
                case 0x01 -> 0x04;
                case 0x02 -> throw new IllegalArgumentException("not implemeted for 7bit datacoding ");
                case 0x03 -> 0x08;
                default -> throw new IllegalArgumentException("unknown datacoding "+datacoding);
            };
            builder.append(hexShort(0x0400));
            builder.append(hexByte(tlvIndexes.get(0)));
            builder.append(hexByte(coding));
            builder.append(hexByte(tlvIndexes.get(1)));
            return builder.toString();
        }

    }



    @Getter
    @Builder
    @Jacksonized
    static class SendUssdCoummand extends Command {
        private final @NonNull String ussd;
        private final String dcs;

        @Override
        public String generateForNewApplet() {
            if(!CommandFormatUtils.isUssd(ussd)) {
                throw new IllegalArgumentException("not ussd string "+ussd);
            }
            if(dcs!=null) {
                if(!dcs.equalsIgnoreCase(hexByte(0x0F))) {
                    throw new IllegalArgumentException("dcs not supported :"+dcs);
                }
            }
            StringBuilder builder = new StringBuilder();
            builder.append(HexFormat.of().toHexDigits((byte)0x03));
            builder.append(HexFormat.of().toHexDigits((byte)ussd.length()));
            builder.append(HexFormat.of().formatHex(ussd.getBytes(StandardCharsets.UTF_8)));
            return builder.toString();
        }

        @Override
        public List<String> generateTlvParamsForLegacy() {
            if(!CommandFormatUtils.isUssd(ussd)) {
                throw new IllegalArgumentException("not ussd string "+ussd);
            }
            String dcsActual = Optional.ofNullable(dcs).orElse(hexByte(0x0F)).toLowerCase();
            return List.of(hexBinaryObj(dcsActual + hexByteArray(ussd.getBytes(StandardCharsets.US_ASCII))));
        }

        @Override
        public String  generateCommandForLegacy(List<Integer> tlvIndexes) {
            return hexByte(0x05)+hexByte(tlvIndexes.get(0));
        }
    }

    @Getter
    @Builder
    @Jacksonized
    static class SetupCallCoummand extends Command {
        private final @NonNull String dest;

        @Override
        public String generateForNewApplet() {
            if(!CommandFormatUtils.isCallNumber(dest)) {
                throw new IllegalArgumentException("not call number "+dest);
            }
            StringBuilder builder = new StringBuilder();
            builder.append(HexFormat.of().toHexDigits((byte)0x04));
            builder.append(HexFormat.of().toHexDigits((byte)dest.length()));
            builder.append(HexFormat.of().formatHex(dest.getBytes(StandardCharsets.UTF_8)));
            return builder.toString();
        }
        @Override
        public List<String> generateTlvParamsForLegacy() {
            if(!CommandFormatUtils.isCallNumber(dest)) {
                throw new IllegalArgumentException("not call number "+dest);
            }
            byte[] codedNumber = convertToBCD(dest.getBytes(StandardCharsets.US_ASCII));
            String callNumberTlv = hexBinaryObj(hexByte(dest.length())+hexByte(0x81)+hexByteArray(codedNumber));
            return List.of(callNumberTlv);
        }

        @Override
        public String  generateCommandForLegacy(List<Integer> tlvIndexes) {
            return hexByte(0x06)+hexByte(tlvIndexes.get(0));
        }

    }

    @Getter
    @Builder
    @Jacksonized
    static class OpenUrlCommand extends Command {
        private final @NonNull String url;

        @Override
        public String generateForNewApplet() {
            if(!CommandFormatUtils.isUrl(url)) {
                throw new IllegalArgumentException("not url "+url);
            }
            StringBuilder builder = new StringBuilder();
            builder.append(HexFormat.of().toHexDigits((byte)0x05));
            builder.append(HexFormat.of().toHexDigits((short)url.length()));
            builder.append(HexFormat.of().formatHex(url.getBytes(StandardCharsets.UTF_8)));
            return builder.toString();
        }
        @Override
        public List<String> generateTlvParamsForLegacy() {
            return List.of(hexASCIIObj(url));
        }

        @Override
        public String  generateCommandForLegacy(List<Integer> tlvIndexes) {
            return hexByte(0x07)+hexByte(tlvIndexes.get(0));
        }
    }

    @Getter
    @Builder
    @Jacksonized
    static class SendFeedback extends Command {
        private final @NonNull String shortcode;
        private final short id;

        @Override
        public String generateForNewApplet() {
            if(!CommandFormatUtils.isCallNumber(shortcode)) {
                throw new IllegalArgumentException("not short number  "+shortcode);
            }
            StringBuilder builder = new StringBuilder();
            builder.append(HexFormat.of().toHexDigits((byte)0x06));
            builder.append(HexFormat.of().toHexDigits((byte)shortcode.length()));
            builder.append(HexFormat.of().formatHex(shortcode.getBytes(StandardCharsets.UTF_8)));
            builder.append(HexFormat.of().toHexDigits((byte)id));
            return builder.toString();
        }
        @Override
        public List<String> generateTlvParamsForLegacy() {
            throw new UnsupportedOperationException("legacy applet not supported");
        }

        @Override
        public String  generateCommandForLegacy(List<Integer> tlvIndexes) {
            throw new UnsupportedOperationException("legacy applet not supported");
        }

    }
}

