package com.octomobi.backendmarketing.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static io.micrometer.common.util.StringUtils.isBlank;

@Slf4j
@UtilityClass
public class Utils {
    private static final Pattern VAR_PATTERN = Pattern.compile("\\{\\{(\\w+)}}");
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final Random random = new Random();

    public static String getRandomQueue(String input) {
        String[] parts = input.split(",");
        if (parts.length == 0) return null;
        return parts[random.nextInt(parts.length)];
    }

    public static String processOutput(String template, String variables) {
        if (isBlank(variables)) {
            return template;
        }

        try {
            Map<String, Object> vars = objectMapper.readValue(variables, new TypeReference<>() {
            });

            Matcher matcher = VAR_PATTERN.matcher(template);
            StringBuilder sb = new StringBuilder();

            while (matcher.find()) {
                String varName = matcher.group(1);
                Object value = vars.getOrDefault(varName, "");
                matcher.appendReplacement(sb, Matcher.quoteReplacement(value.toString()));
            }
            matcher.appendTail(sb);
            return sb.toString();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }
}
