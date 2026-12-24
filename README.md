# rarerss-sdk

RareRSS 对外 SDK：基于 AIDL 与 Binder 的 Android 客户端契约库，包含 API 常量、线协议编解码与绑定辅助。

> 本仓库为 **source-available（源码可见）** 项目，**不是开源软件**，未采用 OSI 认可的开源许可。使用前请阅读 [LICENSE](LICENSE)。

## 模块

| 模块 | 类型 | Maven 坐标 | 内容 |
| --- | --- | --- | --- |
| `rarerss-api` | Android library（AIDL） | `top.genouka:rarerss-api` | RareRSS AIDL 接口、公共常量、线协议模型/编解码与客户端绑定辅助 |

模块开启 `maven-publish`，发布 `release` 变体并附带 sources JAR 与 javadoc JAR。版本号默认为 `0.1.0`。

## 构建

要求 JDK 17+ 与 Android SDK（`compileSdk = 36`、`minSdk = 24`）。Android 构建需通过 `ANDROID_HOME` 或本地 `local.properties` 指向 SDK；**不要提交 `local.properties`**。

Windows：

```bat
cmd /c "gradlew.bat test"
cmd /c "gradlew.bat assembleRelease"
```

其他平台：

```sh
./gradlew test assembleRelease
```

发布仓库 URL 与凭据仅通过 Gradle properties（`rareMavenUrl`、`rareMavenUsername`、`rareMavenPassword`）或环境变量（`RARE_MAVEN_URL`、`RARE_MAVEN_USERNAME`、`RARE_MAVEN_PASSWORD`）提供，仓库中不包含任何凭据。

## 许可

本仓库采用累积适用的双许可：**PolyForm Noncommercial 1.0.0**（禁止商业使用）+ **PolyForm Perimeter 1.0.1**（禁止竞争产品），更严格者优先。允许非商业目的的阅读、研究、修改与分发；商业使用及其他超出许可范围的用途需联系作者 `秋冥散雨_Genouka`（master@genouka.top）。详见 [LICENSE](LICENSE)、`LICENSE-PolyForm-Noncommercial-1.0.0.md`、`LICENSE-PolyForm-Perimeter-1.0.1.md` 与 [NOTICE](NOTICE)。

## 贡献与安全

- 贡献约定见 [CONTRIBUTING.md](CONTRIBUTING.md)。
- 漏洞报告见 [SECURITY.md](SECURITY.md)，请勿在公开 Issue 中披露敏感漏洞细节。
