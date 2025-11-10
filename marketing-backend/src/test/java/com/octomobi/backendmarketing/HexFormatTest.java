package com.octomobi.backendmarketing;

import lombok.SneakyThrows;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.HexFormat;


class HexFormatTest {

	@Test
	@SneakyThrows
	void hexFormatTest() {
		Assertions.assertEquals("000a", HexFormat.of().toHexDigits((short)10));

	}

}
