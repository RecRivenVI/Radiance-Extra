# Radiance Extra 适配器终极架构规范

`Radiance Extra` (`radiance_extra`) 是独立发行、与主仓 `../Radiance/` 保持同级独立的第三方渲染来源适配仓库。依据双方共同确立的三层架构原则（`Radiance` 侧权威见主仓 `documents/design/architecture-third_party_ecosystem.md`），本仓与主仓内置的 Minecraft 原版适配器属于**对等消费同一套公共平台 API 的同级消费者**。

## 编译期硬隔离与版本兼容演进

| 维度 | 当前状态 | 收口目标 |
| --- | --- | --- |
| 编译依赖边界 | 使用 `radiance-api` 和独立发布的游戏访问配置。`verifyPublicAdapters` 从编译路径排除 `Radiance-game` 及 `host`，只借用已编译的 Veil 桥接同伴类再编译其余产品源码。 | 将余下的 Veil 桥接收敛到有真实消费者的公共契约，去掉宿主分类构件。 |
| 第三方模组准入 | `neoforge.mods.toml` 将 11 个可选模组死锁在单补丁版本 `[x.y.z]`，且 `ExtraMixinPlugin` 持有 24 条 `.class` 级 SHA-256（含自校验 `SimulatedDiagramModelCacheAccessor.class`）。 | 放宽 `neoforge.mods.toml` 为语义化**次版本兼容区间**；废除 24 条 `.class` SHA-256，由 `ExtraFamilyPreflight` 构建期从 `@Mixin` 自动提取全量目标类与方法描述符做零类加载校验；纯 `@Accessor`/`@Invoker` 由 ASM 自动放行，局部不兼容仅降级对应来源。 |
| 未提交工作树清理 | 当前存在 Stage 1D 未编译的 7 项变动（`OutlinerPublications`、+3 Catnip SHA-256 等，沿用旧锁与哈希路线）。 | **Phase 0 开工即干净回退至干净基线 `6b87be8`**，随后删除 4 个已归档的 373 行 Ponder PT 死文件与空壳 `FlywheelVisualizationManagerMixins`。 |

## 六大第三方模组家族最终设计裁决

1. **Create / Flywheel**：保留持久实例适配器，收敛接入核心统一的 `PersistentInstanceScene` + `RenderSpace`；当任意 Create 附属模组定义未知 `InstanceType` 或自定义光影着色器时，返回 `supportsVisualization = false` 优雅回退至原版捕获，**严禁抛出 `UnsupportedOperationException` 崩客户端**；解码器复用线程局部 scratch 消除脏实例分配。
2. **Catnip / Outliner / Ponder**：保留 `TemplateMesh` 直交与 Ponder Vulkan 离屏光栅（不恢复 Ponder PT）。Outliner 轮廓（含动态动画 `ChasingAABBOutline` 与淡出轮廓）统一进入核心免锁 `DynamicBatchStream`，废除 `OutlinerPublications` 每框每帧 5 把全局锁；`GhostBlocks` 与 `Outliner` 增加 `O(1)` 空世界早退。
3. **Sable**：保留 `RenderSpace`、`SectionScene`、`SectionHandoff` 与 `WaterVolume`；`SableSingleModel` 改由变更事件触发脏标记（停止静置时每帧分配包装器/流/集合轮询）；`Entry.update()` 复用 scratch 且非交接时跳过 8 角循环；消除 `SableBufferBridge` 的堆 `byte[]` CPU 镜像与热路径 `ModList.isLoaded` 重复查询。
4. **Simulated End Sea & Aeronautics Levitite（保观感性能重造 + 核心窄接口解耦）**：
   - **End Sea（绝不降级 48 层视差、配色、实体遮挡与阴影）**：在核心消费零模组语义的通用 `AnalyticalLayeredVolume` 原语，将投入 TLAS 的 **48 张重叠巨大透明面片**合并为 **1 个包围盒/顶面**，于着色器内沿射线区间 `[tEnter, min(tExit, tSolid)]` 解析步进全部 48 个虚拟水平层（48→1 次 TLAS 相交）；阴影高度图从主线程同步 `SectionCompiler.compile()` 改由 MC 现成 `Heightmap` + 子世界占用在后台增量生成。
   - **Levitite（绝不降级 3D 波动重影、速度驱动 HSV 闪烁与接触消融）**：脱离带 `contacts`/`noise`/`field` 硬编码的核心旧接口，改消费通用 `ComputeGeometryPipeline`；在 Extra 内部完成全量优化——① `LevititeContacts` 迁至后台线程异步维护，迟滞缓冲扩至 **8–16 格**，跳过全空气区段，对超大旋转结构采用围绕晶体的滑动窗口限幅（消除超过 200 万格直接抛 `IllegalStateException` 崩客户端隐患），空世界 `fastutil` 零装箱早退；② 拆分 `levitite.comp` 主体闪烁为 `local_size_x = 32` 消除 **61% 线程空转**，静止状态（`fullness == 0`）跳过动态重影 Compute 与动态 BLAS 构建，`clearance()` 前置粗粒位掩码跳过并启用自适应 `2×2` / `4×4` 细分。
   - 同时移除 301 行 `SpringShaderSourceGuard` SHA-256 守卫（改验顶点格式）、为 `SimulatedStaffCapture` 补齐空手早退、消除绑定合成 `lambda$onRender$3` 与 `ordinal = 1` 的脆性 Mixin。
5. **Veil**：**正式停止对 Quasar（0 行）与 Necromancer（仅 24 行防崩桩）的功能支持宣称**（仅保留最小 `glDeleteBuffers` 防卸载崩溃守卫）；将目前 6,169 行的正则 OpenGL/GLSL 模拟器裁减收口为只服务少数必需图解/屏幕着色器的显式原生替代或基于已有 Veil `GlslParser` AST 转换层，删除 3,000+ 行脆弱正则与冗余 FBO/VAO 模拟。
6. **Voxy**：维持清晰紧凑 `LodScene` 架构并在 **Phase 5 独立后置专项**集中实施并发改造（按区段 seqlock 替代全局 `ReentrantReadWriteLock`、线程局部 `long[32768]` scratch 消除 1.75 MiB/节点克隆、fastutil 去装箱、2–4 阻塞工作线程与 2 ms 批量模型烘焙）。

## 反腐化与独立审查衔接

本仓接入主仓同源的**核心零内部类引用静态检查**与**零生产调用检查**，且在核心架构稳固后接受**原版意图对照独立审查（第二波）**对照各源模组源码与实际渲染呈现进行逐项复认。
