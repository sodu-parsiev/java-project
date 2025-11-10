package com.octomobi.backendmarketing;

import com.octomobi.backendmarketing.command.AppletBytecodeGenerator;
import com.octomobi.backendmarketing.command.AppletBytecodeGeneratorImpl;
import com.octomobi.backendmarketing.command.CommandDataAssembler;
import com.octomobi.backendmarketing.config.AppProperties;
import lombok.SneakyThrows;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;


class AppetByteCodeGeneratorTest {



	@Test
	@SneakyThrows
	void parseTest() {
		AppletBytecodeGenerator gen = new AppletBytecodeGeneratorImpl();

		String yamlContent = """
				- displaytext:
				    text: 'Test 23456 test test test test test test test test test test'
				            """;
		System.out.println(yamlContent);

		String output = gen.generateForLegacyApplet(yamlContent);
		Assertions.assertEquals(
				"007f00007f80780054006500730074002000320033003400350036002000740065007300740020007400650073007400200074006500730074002000740065007300740020007400650073007400200074006500730074002000740065007300740020007400650073007400200074006500730074002000740065007300746200",
				output
		);
	}
	@Test
	void parseTest2() {
		AppletBytecodeGenerator gen = new AppletBytecodeGeneratorImpl();

		String yamlContent = """
				- sendsms:
				    shortcode: '16480'
				    datacoding: 1
				    text: "START MVD"
				            """;
		System.out.println(yamlContent);

		String output = gen.generateForLegacyApplet(yamlContent);
		Assertions.assertEquals(
				"001a000017040505816184f004095354415254204d56440400000401",

				output
		);
	}
	@Test
	void parseTest3() {
		AppletBytecodeGenerator gen = new AppletBytecodeGeneratorImpl();

		String yamlContent = """
				- displaytext:
				    text: 'text is shown here text is shown here text is shown here text is shown here'
				- displaytext:
				    text: 'press OK press OK press OK'
				- sendsms:
				    shortcode: '16480'
				    datacoding: 3
				    text: "START MVD YOO"
				            """;
		System.out.println(yamlContent);

		String output = gen.generateForLegacyApplet(yamlContent);
		Assertions.assertEquals(
				"00fd0000f680960074006500780074002000690073002000730068006f0077006e0020006800650072006500200074006500780074002000690073002000730068006f0077006e0020006800650072006500200074006500780074002000690073002000730068006f0077006e0020006800650072006500200074006500780074002000690073002000730068006f0077006e002000680065007200658034007000720065007300730020004f004b0020007000720065007300730020004f004b0020007000720065007300730020004f004b040505816184f0801a005300540041005200540020004d0056004400200059004f004f620062010400020803",
				output
		);
	}
	@Test
	void parseTest4() {
		AppletBytecodeGenerator gen = new AppletBytecodeGeneratorImpl();

		String yamlContent = """
				- displaytext:
				    text: 'text is shown here'
				- sendsms:
				    shortcode: '16480'
				    datacoding: 3
				    text: "START MVD"
				            """;
		System.out.println(yamlContent);

		String output = gen.generateForLegacyApplet(yamlContent);
		Assertions.assertEquals(
				"004b00004680240074006500780074002000690073002000730068006f0077006e00200068006500720065040505816184f08012005300540041005200540020004d0056004462000400010802",

				output
		);
	}
	@Test
	void parseTest5() {
		AppletBytecodeGenerator gen = new AppletBytecodeGeneratorImpl();
		String yamlContent = """
				- displaytext:
				    text: 'Click to open URL'
				- openurl:
				    url: 'https://ludogamehero.myarena.gg/'
				            """;
		System.out.println(yamlContent);
		String output = gen.generateForLegacyApplet(yamlContent);
		Assertions.assertEquals(
				"004d00004b80220043006c00690063006b00200074006f0020006f00700065006e002000550052004c042068747470733a2f2f6c75646f67616d656865726f2e6d796172656e612e67672f62000701",
				output
		);
	}
	@Test
	void parseTest6() {
		AppletBytecodeGenerator gen = new AppletBytecodeGeneratorImpl();
		String yamlContent = """
				- displaytext:
				    text: 'text 1 2 3 4 5'
				- sendsms:
				    shortcode: '16480'
				    datacoding: 3
				    text: "START MVD"
				- displaytext:
				    text: 'text 1 2 3 4 5 6 7 8 9'
				- sendsms:
				    shortcode: '16480'
				    datacoding: 1
				    text: "YY"
				            """;
		System.out.println(yamlContent);
		String output = gen.generateForLegacyApplet(yamlContent);
		Assertions.assertEquals(
				"007c000070801c00740065007800740020003100200032002000330020003400200035040505816184f08012005300540041005200540020004d00560044802c0074006500780074002000310020003200200033002000340020003500200036002000370020003800200039040259596200040001080262030400010404",
				output
		);
	}
	@Test
	void parseTest7() {
		AppletBytecodeGenerator gen = new AppletBytecodeGeneratorImpl();
		String yamlContent = """
				- displaytext:
				    text: 'This is ussd test'
				- sendussd:
				    ussd: '*213*3123#'
				    dcs: '0f'
				            """;
		System.out.println(yamlContent);
		String output = gen.generateForLegacyApplet(yamlContent);
		Assertions.assertEquals(
				"0038000036802200540068006900730020006900730020007500730073006400200074006500730074040b0f2a3231332a333132332362000501",
				output
		);
	}
	@Test
	void parseTest8() {
		AppletBytecodeGenerator gen = new AppletBytecodeGeneratorImpl();
		String yamlContent = """
				- displaytext:
				    text: 'This is ussd test'
				- sendussd:
				    ussd: '*213*3123#'
				            """;
		System.out.println(yamlContent);
		String output = gen.generateForLegacyApplet(yamlContent);
		Assertions.assertEquals(
				"0038000036802200540068006900730020006900730020007500730073006400200074006500730074040b0f2a3231332a333132332362000501",
				output
		);
	}
	@Test
	void parseTest9() {
		AppletBytecodeGenerator gen = new AppletBytecodeGeneratorImpl();
		String yamlContent = """
				- displaytext:
				    text: 'This is a call test yo'
				- setupcall:
				    dest: '16480'
				            """;
		System.out.println(yamlContent);
		String output = gen.generateForLegacyApplet(yamlContent);
		Assertions.assertEquals(
				"003c00003a802c005400680069007300200069007300200061002000630061006c006c0020007400650073007400200079006f040505816184f062000601",
				output
		);

	}
}
