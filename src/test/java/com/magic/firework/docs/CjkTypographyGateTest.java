package com.magic.firework.docs;

import static com.magic.firework.docs.GateAssertions.assertClean;
import static com.magic.firework.docs.GateAssertions.assertViolation;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CjkTypographyGateTest {

	@Test
	void repositoryChineseTypographyIsClean() {
		assertClean(CjkTypographyGate.check(DocRoot.resolve()));
	}

	@Test
	void cleanChinesePasses(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6587\u6863\u95e8\u7981", "",
				"\u6587\u6863\u95e8\u7981\u5728 `./gradlew build` \u91cc\u8fd0\u884c\uff08\u5171 6 \u9879\uff09\u3002");
		assertClean(CjkTypographyGate.check(root));
	}

	@Test
	void missingSpaceFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6807\u9898", "",
				"\u6bcf\u4e2aplugin \u90fd\u8981\u6ce8\u518c\u3002");
		assertViolation(CjkTypographyGate.check(root), "half-width space");
	}

	@Test
	void halfWidthMarkFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6807\u9898", "",
				"\u670d\u52a1\u7aef,\u5ba2\u6237\u7aef\u3002");
		assertViolation(CjkTypographyGate.check(root), "full-width mark");
	}

	@Test
	void fullWidthDigitsFail(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6807\u9898", "",
				"\u5171 \uff11\uff12\uff13 \u9879\u3002");
		assertViolation(CjkTypographyGate.check(root), "full-width ASCII");
	}

	@Test
	void politeSecondPersonFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6807\u9898", "",
				"\u8bf7\u60a8\u5148\u8bfb\u6587\u6863\u3002");
		assertViolation(CjkTypographyGate.check(root), "second person");
	}

	@Test
	void trailingSpaceFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6807\u9898", "",
				"\u884c\u5c3e\u591a\u4e86\u7a7a\u683c ");
		assertViolation(CjkTypographyGate.check(root), "trailing whitespace");
	}

	@Test
	void codeSpanAndLinkTargetAreExempt(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6807\u9898", "",
				"\u5199 `\u6bcf\u4e2aplugin` \u548c [\u94fe\u63a5](a.md) \u90fd\u4e0d\u62a5\u9519\u3002");
		assertClean(CjkTypographyGate.check(root));
	}
}
