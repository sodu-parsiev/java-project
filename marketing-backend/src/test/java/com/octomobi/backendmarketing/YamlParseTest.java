package com.octomobi.backendmarketing;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import lombok.SneakyThrows;
import org.junit.jupiter.api.Test;
import com.octomobi.backendmarketing.command.Command;

import java.util.List;


class YamlParseTest {

	@Test
	@SneakyThrows
	void parseTest() {
		String yamlContent = """
              - displaytext:
                  text: "Привет 0ctomobi!"
              - sendsms:
                  shortcode: "12345"
                  datacoding: 3
                  text: "ab09224455"
              - sendussd:
                  ussd: "*134#23"
              - setupcall:
                  dest: "123"
              - openurl:
                  url: "http://abc123"
              - sendfeedback:
                  id: 12
                  shortcode: "2132"
                """;

		ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());

		// Register our custom deserializer

		List<Command> desc = yamlMapper.readValue(yamlContent, new TypeReference<>() {});

		for (Command wrapper : desc) {
			System.out.println("cmd: "+wrapper.getClass().getName() + " - "+wrapper.generateForNewApplet());
		}
	}

}
