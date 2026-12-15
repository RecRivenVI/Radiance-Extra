# 开发与构建

本仓库独立构建，与 `Radiance` 目录同级，不被本体 Gradle 包含。现行过渡期先在配套本体仓库执行本地开发构件发布（只写本机 Maven，不推送远端）：

```powershell
.\gradlew.bat :version:1.21.1-neoforge:publishToMavenLocal
```

再在本仓库根目录执行：

```powershell
.\gradlew.bat spotlessApply
.\gradlew.bat check verifyRelease
.\gradlew.bat verifyCompliance --strict
```

## 隔离边界与 Phase 0–4 演进契约

1. 本仓使用 `radiance-api` 编译公共调用，Veil 桥接仍有一组类需要 `Radiance-game` 的 `host` 分类。`check` 会运行 `verifyPublicAdapters`，移除宿主后单独编译剩余源码。开发和单测通过 `Radiance-probe` 的 `access` 分类取得与主包同源的访问转换配置。详见[适配器架构](../design/architecture-extra_adapters.md)。
2. **版本事实与本地输入**：API 数据合同与 ABI 版本以主仓 `render_abi.def` 为准，本仓 `target.properties` 与 [inputs.toml](../../inputs.toml) 登记开发依赖；本机文件路径仅写被忽略的 `local.toml`。自 Phase 2 起不再于同版本迭代中累积数十条 `inputs.toml` 哈希，仅在里程碑冻结时登记单条权威构建哈希。
3. **验证与隔离运行**：产品 Mixin、来源格式转换与特定适配保留在本仓库，探针与原生工具不进入 Extra 产品 JAR；自动运行严格使用项目内 1920×1080 静音隔离实例，不直接操作 Prism。浮空水晶世界计算着色器构建期调用 `VULKAN_SDK` 中的 `glslangValidator` 编译打包。
