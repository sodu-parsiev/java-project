package com.octomobi.backendmarketing;

import com.octomobi.backendmarketing.command.AppletBytecodeGeneratorImpl;
import com.octomobi.backendmarketing.command.CommandDataAssembler;
import com.octomobi.backendmarketing.config.AppProperties;
import lombok.SneakyThrows;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;


class CommandDataAssemblerTest {



	@Test
	@SneakyThrows
	void parseTest() {

		CommandDataAssembler assembler = new CommandDataAssembler(
				new AppProperties(8,
						2048,
						"",
						"",
						"",
						24
				),new AppletBytecodeGeneratorImpl()
		);
		String yamlContent = """
				- displaytext:
				    text: 'মানুষের মনের সকল কথা বুঝতে "OK" চেপে সাবস্ক্রাইব করুন(৳২.00+VAT+SD/দিন)'
				- displaytext:
				    text: "সাবস্ক্রাইব নিশ্চিত করতে OK দিন।"
				- sendfeedback:
				    id: 1
				    shortcode: "25012"
				            """;
		System.out.println(yamlContent);

		List<String> lists = assembler.createHexSmsList(yamlContent, 12,"040000");

		lists.forEach(System.out::println);

		Assertions.assertArrayEquals(
				List.of("070003000201700000ee0d000000000400000000000000000000000c01008e09ae09be09a809c109b709c709b0002009ae09a809c709b0002009b8099509b20020099509a509be002009ac09c1099d09a409c700200022004f004b00220020099a09c709aa09c7002009b809be09ac09b809cd099509cd09b009be098709ac0020099509b009c109a800",
						"0500030002022809f309e8002e00300030002b005600410054002b00530044002f09a609bf09a8002901004009b809be09ac09b809cd099509cd09b009be098709ac002009a809bf09b609cd099a09bf09a40020099509b009a409c70020004f004b002009a609bf09a809640605323530313201").toArray(),
				lists.toArray()

		);
	}
	@Test
	@SneakyThrows
	void parseLegacyTest() {

		CommandDataAssembler assembler = new CommandDataAssembler(
				new AppProperties(8,
						2048,
						"",
						"",
						"",
						24
				), new AppletBytecodeGeneratorImpl()
		);
		String yamlContent = """
				- displaytext:
				    text: 'Тестик'
				            """;
		System.out.println(yamlContent);

		List<String> lists = assembler.createHexSmsList(yamlContent, 12,"020000");

		lists.forEach(System.out::println);

		Assertions.assertArrayEquals(
				List.of("02700000230d000000000200000000000000000013000013800c04220435044104420438043a6200").toArray(),
				lists.toArray()
		);
		String yamlContent2 = """
				- displaytext:
				    text: 'Test 23456 test test test test test test test test test test'
				            """;
		System.out.println(yamlContent2);

		List<String> lists2 = assembler.createHexSmsList(yamlContent2, 12,"020000");

		lists.forEach(System.out::println);

		Assertions.assertArrayEquals(
				List.of(
						"0700030002017000008f0d00000000020000000000000000007f00007f80780054006500730074002000320033003400350036002000740065007300740020007400650073007400200074006500730074002000740065007300740020007400650073007400200074006500730074002000740065007300740020007400650073007400200074006500",
						"050003000202730074002000740065007300746200"
				).toArray(),
				lists2.toArray()
		);
	}

}
