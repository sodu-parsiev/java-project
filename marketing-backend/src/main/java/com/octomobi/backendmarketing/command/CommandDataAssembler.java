package com.octomobi.backendmarketing.command;

import com.octomobi.backendmarketing.config.AppProperties;
import com.octomobi.backendmarketing.service.crypt.ScpAttributes;
import com.octomobi.backendmarketing.service.crypt.SmsEncoderDecoder;
import lombok.NonNull;
import org.springframework.stereotype.Service;

import java.nio.ByteBuffer;
import java.util.HexFormat;
import java.util.List;

@Service
public class CommandDataAssembler {
    private final @NonNull SmsEncoderDecoder encoderDecoder;

    private final @NonNull AppletBytecodeGenerator generator;

    public CommandDataAssembler(
            @NonNull AppProperties properties,
            @NonNull AppletBytecodeGenerator generator
    ) {
        encoderDecoder = new SmsEncoderDecoder(properties.internalBufferSize());
        this.generator = generator;
    }

    public List<String> createHexSmsList(@NonNull String yaml, int campaignId, String tar) {

        String commandsCode = switch (tar) {
            case "040000" -> generator.generateForApplet(yaml, campaignId);
            case "020000" -> generator.generateForLegacyApplet(yaml);
            default -> throw new IllegalStateException("unknown tar value: " + tar);
        };
        return encoderDecoder.cmdToSms(
                ByteBuffer.wrap(HexFormat.of().parseHex(commandsCode)),
                new ScpAttributes(
                        (short)0x0000,
                        (byte)0x00,
                        null,
                        (byte)0x00,
                        null,
                        ByteBuffer.allocate(4).put((byte)0x00).put(HexFormat.of().parseHex(tar)).flip().getInt()
                ),
                0x0000000000000
        ).stream().map(buffer -> HexFormat.of().formatHex(buffer.array())).toList();
    }


}
