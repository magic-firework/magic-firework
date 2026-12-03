# README.zh.md

[English](README.md) | 中文

一个 Minecraft 烟花模组。

## 运行要求

- Gradle 自身需要 **JDK 25+**（Fabric Loom 1.19 要求）。wrapper 会通过 [`gradle/gradle-daemon-jvm.properties`](gradle/gradle-daemon-jvm.properties) 自动取用它，所以 `JAVA_HOME` 可以指向别处——只要机器上装了 JDK 25 即可。
- 模组按 **Java 17** 编译（Minecraft 1.20.1），`fabric.mod.json` 声明 `java >= 17`。

## 构建

```bash
./gradlew build
```

## 提交前钩子

`npm run hooks:install` 把本克隆的 Git 指向 `.githooks`。此后每次提交都会在整个仓库上跑 `npm run gates` 与 `npm run i18n:check`（几秒钟），遇到第一个失败就停下；`git commit --no-verify` 可跳过单次检查。CI 无论如何仍会跑这两条命令和构建。

## 文档

内容契约见 [`docs/content-format.zh.md`](docs/content-format.zh.md)；哪类事实归哪份文件、页面该怎么写，见 [`docs/AGENTS.md`](docs/AGENTS.md)；改 `src/` 下的代码前先读 [`docs/architecture.zh.md`](docs/architecture.zh.md)。`docs/` 下的每个页面都以英文与简体中文成对维护，`npm run i18n:check` 验证每一对都完整且一致。

## 许可证

本项目采用 **Mozilla Public License 2.0（MPL-2.0）**。全文见 [LICENSE](LICENSE)。

简单说：你可以使用、修改并再分发这个模组，包括放进闭源整合包；但如果你分发了 MPL 覆盖源文件的修改版本，这些修改文件必须以源码形式按 MPL-2.0 提供。
