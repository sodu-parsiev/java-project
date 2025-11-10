package com.octomobi.backend.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.octomobi.backend.dto.CommandDto;
import com.octomobi.backend.dto.ParsedAppletDto;
import lombok.experimental.UtilityClass;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@UtilityClass
public class Utils {
    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<CommandDto> parseCommands(List<CommandDto> commandList) {
        List<CommandDto> parsedCommands = new ArrayList<>();
        int counter = 1;

        for (CommandDto command : commandList) {
            try {
                List<JsonNode> instructions = objectMapper.readValue(command.getInstruction(), new TypeReference<>() {
                });
                for (JsonNode node : instructions) {
                    parsedCommands.add(new CommandDto(counter++, node.get("instruction").asText()));
                }
            } catch (Exception e) {
                throw new RuntimeException("Error parsing instruction JSON for command: " + command.getId(), e);
            }
        }
        return parsedCommands;
    }

    public List<ParsedAppletDto> parseApplet(String instructionJson) {
        try {
            List<JsonNode> nodes = objectMapper.readValue(instructionJson, new TypeReference<>() {
            });
            return nodes.stream()
                    .map(node -> new ParsedAppletDto(node.get("id").asInt(), node.get("instruction").asText()))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            throw new RuntimeException("Error parsing instruction JSON", e);
        }
    }
}
