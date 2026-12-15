# 渲染来源依赖

本仓库对接的第三方渲染来源版本由 `versions/1.21.1-neoforge/target.properties` 与 [inputs.toml](../../inputs.toml) 声明，本机路径仅写在被 Git 忽略的 `local.toml`，物理渲染协议与 ABI 整数常量以配套 `../Radiance/` 的 `render_abi.def` 为唯一事实源。长期隔离演进见 [Extra 适配器架构规范](../design/architecture-extra_adapters.md)。

## 本体平台与兼容策略

- 日常联调由 `local.toml` 指向配套发行 JAR。[inputs.toml](../../inputs.toml) 中的 `radiance` 只登记这个构件的 SHA-256。更新时先核对主仓发行检查、DLL 与 PDB 身份，再替换哈希。历史构件单独保存。
- `radiance-api` 只供开发编译。`Radiance-game` 的 `host` 分类提供剩余 Veil 桥接所需的内部类型。`Radiance-probe` 供探针编译，其 `access` 分类单独提供开发用游戏访问配置。三者均不打入配套发行包。构建顺序见[开发说明](../development/setup-development.md)。
- **兼容性元数据与 ASM 结构校验演进**：现行 `neoforge.mods.toml` 中的可选模组仍处于阶段过渡期精确版本登记，伴随 Phase 2–4 将逐步**放宽为语义化次版本兼容区间**；同时废除 `ExtraMixinPlugin` 的 24 条 `.class` 逐类 SHA-256 白名单，改由 `ExtraFamilyPreflight` 在启动期依据 `@Mixin` 自动生成全目标类与方法描述符清单执行零类加载校验，纯 `@Accessor`/`@Invoker` 自动放行，未知修改只针对对应来源局部退回捕获，绝不引发全局熔断或硬崩溃。

## 各来源支持边界摘要

| 模组家族 | 当前与终极支持定位 |
| --- | --- |
| **Create / Flywheel** | `radiance_extra:instancing` 持久后端（随 Phase 2 并入核心单一持久实例引擎）；Create 附属自定义 `InstanceType`/光影着色器改走平滑捕获/跳过回退，不崩溃。 |
| **Catnip / Outliner / Ponder** | `TemplateMesh` 走直接局部几何，Outliner 在 Phase 2/4 统一进入免锁动态合批流；Ponder 保持 Vulkan 离屏光栅，已归档 Ponder PT 死代码及空 Flywheel mixin 已在 Phase 0 清理。 |
| **Sable / Sable Companion** | 持久 `RenderSpace`、`SectionScene`、`SectionHandoff` 与 `WaterVolume` 一等公民支持；`SableSingleModel` 等将收口为事件驱动脏标记并移除 CPU 镜像缓冲。 |
| **Simulated / Aeronautics / Offroad** | **100% 保留 End Sea 48 层视差/阴影与 Levitite 3D 重影/HSV 闪烁/接触消融观感**，于 Phase 4 完成保观感性能优化（1 层世界空间解析步进 + 异步接触网格 + 无空转 Compute + 窄核心接口）。 |
| **Veil** | 收缩至面向已适配离屏/图解/屏幕覆盖与 `DynamicBufferShard` 的精简兼容层；**正式撤出 Quasar 与 Necromancer 的支持宣称**（仅保留防卸载崩溃安全桩）。 |
| **Voxy** | 仅限登记本地兼容测试构建 `0.2.20-beta.1+1.21.1-neoforge`，完整并发重造与远景光源闭合列为核心稳定后的 **Phase 5 独立后置专项**。 |
