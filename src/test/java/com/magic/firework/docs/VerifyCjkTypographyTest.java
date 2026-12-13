package com.magic.firework.docs;

import static com.magic.firework.docs.GateAssertions.assertClean;
import static com.magic.firework.docs.GateAssertions.assertViolation;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifyCjkTypographyTest {

	@Test
	void repositoryChineseTypographyIsClean() {
		assertClean(VerifyCjkTypography.check(DocRoot.resolve()));
	}

	@Test
	void cleanChinesePasses(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6587\u6863\u95e8\u7981", "",
				"\u6587\u6863\u95e8\u7981\u5728 `./gradlew build` \u91cc\u8fd0\u884c\uff08\u5171 6 \u9879\uff09\u3002");
		assertClean(VerifyCjkTypography.check(root));
	}

	@Test
	void missingSpaceNamesLineColumnAndSnippet(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6807\u9898", "", "\u7528Fabric\u52a0\u8f7d\u3002");
		GateReport report = VerifyCjkTypography.check(root);
		assertViolation(report, "docs/a.zh.md:3:1  a Han character touches a Latin letter or digit");
		assertViolation(report, "\"\u7528Fabric");
	}

	@Test
	void snippetIsTruncatedAtTheStartAndEnd(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6807\u9898", "",
				"\u8bf7\u5148\u4ed4\u7ec6\u786e\u8ba4\u4e00\u4e0b\u60a8\u8fd9\u4ef6\u4e8b"
						+ "\u7684\u5168\u90e8\u7ec6\u8282\u8bf4\u660e");
		assertViolation(VerifyCjkTypography.check(root),
				"docs/a.zh.md:3:9  use U+4F60 (ni) as the second person, not U+60A8 "
						+ "(\"\u2026\u4ed4\u7ec6\u786e\u8ba4\u4e00\u4e0b\u60a8\u8fd9\u4ef6"
						+ "\u4e8b\u7684\u5168\u90e8\u2026\")");
	}

	@Test
	void snippetWithoutTruncationIsTheWholeLine(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6807\u9898", "", "\u60a8");
		assertViolation(VerifyCjkTypography.check(root), "not U+60A8 (\"\u60a8\")");
	}

	@Test
	void halfWidthMarkFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6807\u9898", "", "\u670d\u52a1\u7aef,\u5ba2\u6237\u7aef\u3002");
		assertViolation(VerifyCjkTypography.check(root), "use the full-width mark after Chinese prose");
	}

	@Test
	void fullWidthDigitsFail(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6807\u9898", "", "\u5171 \uff11\uff12\uff13 \u9879\u3002");
		assertViolation(VerifyCjkTypography.check(root),
				"full-width ASCII (\uff11); write half-width letters and digits");
	}

	@Test
	void politeSecondPersonFails(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6807\u9898", "", "\u8bf7\u60a8\u5148\u8bfb\u6587\u6863\u3002");
		assertViolation(VerifyCjkTypography.check(root), "second person");
	}

	@Test
	void trailingSpaceFailsAtItsColumn(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6807\u9898", "", "\u884c\u5c3e\u591a\u4e86\u7a7a\u683c ");
		assertViolation(VerifyCjkTypography.check(root), "docs/a.zh.md:3:7  trailing whitespace");
	}

	@Test
	void codeSpanAndLinkTargetAreExempt(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6807\u9898", "",
				"\u5199 `\u6bcf\u4e2aplugin` \u548c [\u94fe\u63a5](a.md) \u90fd\u4e0d\u62a5\u9519\u3002");
		assertClean(VerifyCjkTypography.check(root));
	}

	@Test
	void indentedCodeIsNotProse(@TempDir Path root) {
		Fixtures.write(root, "docs/a.zh.md", "# \u6807\u9898", "", "\u793a\u4f8b\uff1a", "",
				"    \u7528Fabric\u52a0\u8f7d");
		assertClean(VerifyCjkTypography.check(root));
	}

	@Test
	void missingFinalNewlineIsReportedAtTheLastLine(@TempDir Path root) {
		Fixtures.writeRaw(root, "docs/a.zh.md", "# \u6807\u9898\n\n\u6b63\u6587\u3002");
		assertViolation(VerifyCjkTypography.check(root),
				"docs/a.zh.md:3  the file must end with exactly one newline");
	}
}
