# Contributing

本仓库是 RareRSS SDK 的公开快照。提交前请阅读 [LICENSE](LICENSE)：本仓库为 **source-available**，并非开源许可，贡献同样受其约束。

## 提交约定

- 改动保持小而聚焦，提交说明请写清动机、影响的契约（AIDL / 信封格式 / JSON 字段）与兼容性。
- 本仓库是**公开发布快照**，不继承内部仓库历史。不要提交内部文档、宿主应用实现、示例工程、密钥/凭据/token、签名文件、内网域名、本机绝对路径或构建产物。
- 历史契约名保持不变，包括包名、AIDL 包名、权限名、Action/Extra 常量与宿主组件名；兼容依赖这些名称的现有宿主与客户端。
- 契约只增不改：新增 AIDL 方法/字段保持向后兼容，不重排或删除已有 AIDL 方法；破坏性变更必须递增对应的 `API_VERSION` 并发布新的主版本。
- 不要移除或绕过已有测试；新增或修改行为请同时补充单元测试。

## 测试

提交前请运行单元测试（Windows 使用 `cmd /c "gradlew.bat test"`，其他平台使用 `./gradlew test`）；涉及 Android 构建脚本时也请运行 `assembleRelease`。CI 与本地构建不得依赖任何私有签名配置。

## 许可

提交贡献即表示你同意该贡献按本仓库相同的双许可发布：PolyForm Noncommercial 1.0.0 与 PolyForm Perimeter 1.0.1 累积适用，更严格者优先。商业授权或其他例外请联系 master@genouka.top。
