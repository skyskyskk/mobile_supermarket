---
name: android-dev-guidelines
description: Android 软件开发基本准则与架构准则的集合。当编写、审查或重构 Android 代码（尤其是 Kotlin + Jetpack Compose 项目）时，需要统一代码风格、命名、分层架构、依赖方向、状态管理、性能与测试标准时使用本技能。适用于新功能开发、Code Review、技术债治理与新人上手场景。
agent_created: true
---

# Android 开发准则

## 概述

本技能沉淀了一套可执行的 Android 开发准则，分为两类：

- **基本准则**：代码风格、命名、Kotlin/Compose 用法、资源与依赖管理、性能、安全、测试等日常编码规范。
- **架构准则**：分层、依赖方向、状态管理、导航、模块化、依赖注入、错误处理等结构性约定。

目标是让不同开发者写出的代码风格一致、职责清晰、可测试、可维护。

## 适用技术栈

本项目采用以下技术栈，准则以此为准，其他项目可类比调整：

| 维度 | 选型 |
|------|------|
| 语言 | Kotlin |
| UI | Jetpack Compose + Material 3 |
| 构建 | Gradle Kotlin DSL（`build.gradle.kts`）+ Version Catalog（`libs.versions.toml`） |
| SDK | minSdk 24 / targetSdk 37 / compileSdk 37 |
| 架构建议 | MVVM / MVI + 单向数据流（UDF） |

## 如何使用本技能

按任务类型选择动作：

1. **编写新功能**：先读 `references/architecture.md` 确认分层与依赖方向，再按 `references/coding-standards.md` 落代码。
2. **Code Review / 审查**：用文末「审查清单」逐项核对，命中问题定位到对应 reference 章节。
3. **重构 / 治理技术债**：对照架构准则找出违规点（如跨层依赖、ViewModel 持有 Context、Composable 中做耗时操作），分批修复。
4. **新人上手**：通读两份 reference，按「审查清单」自测。

> 详细规则只放在 `references/` 中，本文件仅保留速查与索引，避免内容重复。

## 核心原则（速查）

1. **单一职责**：每个类/函数只做一件事；Composable 只负责渲染，状态与逻辑上移到 ViewModel。
2. **依赖向内**：UI → ViewModel → UseCase → Repository → DataSource，禁止反向依赖；领域层不依赖 Android 框架。
3. **状态驱动 UI**：UI 是状态的函数；状态不可变，变更通过明确事件触发。
4. **单向数据流**：事件向上、状态向下；禁止 UI 直接修改 ViewModel 内部状态。
5. **显式依赖**：通过构造函数注入依赖，避免全局单例硬编码与可变静态状态。
6. **可测试**：业务逻辑不依赖 Android 运行时；优先纯 Kotlin 单元测试。
7. **资源显式**：字符串、颜色、尺寸进 `res/`，禁止硬编码文案与魔法数字。
8. **最小权限**：只申请必要权限，运行时权限按需申请并处理拒绝。

## 详细准则索引

| 主题 | 文件 | 何时加载 |
|------|------|----------|
| 基本准则（编码/命名/Compose/资源/性能/安全/测试） | `references/coding-standards.md` | 写代码、Review、定规范时 |
| 架构准则（分层/依赖/状态/导航/模块化/DI/错误） | `references/architecture.md` | 设计功能、重构、评审架构时 |

## 审查清单

每次提交或 Review 逐项确认：

- [ ] 命名符合 Kotlin/Compose 约定，无硬编码文案与魔法数字
- [ ] Composable 无耗时/阻塞操作，状态已上移到 ViewModel
- [ ] 依赖方向正确，领域层与数据层不反向依赖 UI
- [ ] 状态不可变且通过事件更新，无双向直接修改
- [ ] ViewModel 不持有 Activity/Context/View 引用
- [ ] 依赖通过构造函数注入，无隐藏全局单例
- [ ] 页面状态覆盖 Loading / Success / Error / Empty
- [ ] 关键业务逻辑有单元测试，UI 有关键路径测试
- [ ] 无未使用资源、无冗余依赖
- [ ] 权限按需申请，敏感数据不明文存储或写入日志

## Resources

### references/

- `coding-standards.md` — Android / Kotlin / Compose 基本编码准则。
- `architecture.md` — 分层架构与工程结构准则。
