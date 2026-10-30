# 项目规范

本文件补充根目录[仓库规范](../AGENTS.md)。

## 项目信息

| 项 | 值 |
| --- | --- |
| 产品显示名 | Radiance Extra |
| 模组 ID | `radiance_extra` |
| Java 包 | `com.radiance.extra` |
| 入口类 | `RadianceExtra` |
| 业务 | Radiance 的第三方绘制来源适配 |
| 文档主语言 | 简体中文 |
| 首页语言 | 简体中文 |
| 参考 Target | `1.21.1-neoforge` |

## Target

| Target | 加载器版本 | Java |
| --- | --- | --- |
| `1.21.1-neoforge` | 21.1.259 | 21 |

## 补充规则

- **X-01 [判断]** 本仓库与 Radiance 为同级独立仓库；不修改模板、Radiance Git、旧 MCVR 或外部游戏实例。未经用户授权不提交、推送、创建远端或使用子代理。
- **X-02 [判断]** 只依赖版本明确的 Radiance 公共接入能力，不内嵌本体或复制 API；来源专属解释保留在本仓库。
- **X-03 [判断]** 自动验证仅项目内、1920×1080、静音，不使用 Computer-Use。测试环境、故障恢复和人工验收采用 Radiance 的 X-03、X-11 与 X-14。
- **X-04 [判断]** 两仓库源码与构建合计执行 Radiance 的 X-12 存储预算，不因目录分离而漏算；唯一证据和不明归属不删除。
