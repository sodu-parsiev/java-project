package com.octomobi.backendmarketing.command;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import lombok.SneakyThrows;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

import static com.octomobi.backendmarketing.command.CommandFormatUtils.*;

@Component
public class AppletBytecodeGeneratorImpl implements AppletBytecodeGenerator {
    private final YAMLMapper mapper = new YAMLMapper();
    @Override
    @SneakyThrows
    public String generateForApplet(String descriptor, int campaignId) {
        List<Command> cl = mapper.readValue(descriptor, new TypeReference<>() {});
        return HexFormat.of().toHexDigits(campaignId) + cl.stream().map(Command::generateForNewApplet).collect(Collectors.joining());
    }

    @Override
    @SneakyThrows
    public String generateForLegacyApplet(String descriptor) {
        List<Command> cl = mapper.readValue(descriptor, new TypeReference<>() {});



        List<String> tlvList = new ArrayList<>();
        List<String> commandList = new ArrayList<>();
        Map<String, Integer> tlvMap = new HashMap<>();
        cl.forEach( command -> {
            List<Integer> indexes = new ArrayList<>();
            command.generateTlvParamsForLegacy().forEach( tlv -> {
                int next;
                Integer indexOrNull = tlvMap.get(tlv);
                if(indexOrNull != null) {
                    next = indexOrNull;
                } else {
                    next =  tlvList.size();
                    tlvList.add(tlv);
                    tlvMap.put(tlv, next);
                }
                indexes.add(next);
            });
            commandList.add(command.generateCommandForLegacy(indexes));
        });
        String tlvHex = String.join("", tlvList);

        String tlvAndFooter =  tlvHex + String.join("", commandList);
        String partialEnvLength = hexShort(tlvHex.length()/2+5);
        return hexShortLV("00"+ partialEnvLength + tlvAndFooter);
    }
}
