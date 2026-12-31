# Phase 1 状态与验收证据（RFM-002..006）

> **治理口径（2026-12-31）：** v3.2 三份审查稿及基线缺件见 [治理索引](../governance/README.md)。本页的“全部本地、无 push”“6条声明边”“Risk Spike 未做”等是各自日期的历史快照：其后分支已推送供审查、门禁当前为7条并已同步至 [MODULE_DEPENDENCY_RULES](MODULE_DEPENDENCY_RULES.md)。当前 Spike 自评/独立复核/正式状态以 v3.2 状态矩阵为准；报告自评不等于独立通过，Phase 3 继续 **CLOSED**。

> 时间：2026-12-30  
> 代码提交：`03cad777e19763f5dd4ba29d93a4016c73ad1ccd0aa832b1219eea4b9580a428`（其后文档提交不改变 JAR）  
> 约束：全部本地，无 push、无远端 tag、无远端 CI 执行。  
> **历史范围说明：**本页记录 Phase 1 当时的产物与验收，`e5cf…`、4 项测试和当时的检出状态是历史快照，不是最新构建。其后 RFM-013 原型仅在独立本地分支验证；其已验证子集已提升为正式 [Runtime Data Contracts v1](RUNTIME_DATA_CONTRACTS_V1.md)，最新生产产物、测试总数与风险边界以该规范、[冻结证据摘要](evidence/runtime-data-v1-evidence.txt) 和当前 `fabric/rewrite` 为准。

| Issue | 状态 | 证据 / 尚未完成 |
|---|---|---|
| RFM-002 记录候选版本 | 已记录；未宣称最终发布锁定 | BUILD_BASELINE 固定并实测 MC26.4.1/Java25/Gradle9.9.4/Loom1.20.2/Loader0.20.1/API0.170.1+26.4.1；后续业务依赖/发布基线仍待定 |
| RFM-003 Gradle 引导 | 已通过本地验证 | 多项目 + Wrapper，clean build；见 BUILD_BASELINE |
| RFM-004 Loom 多项目打包 | **Validated（限定范围）** | 含真实 MC `Identifier` 类型的 Loom 子项目 rims-api、Fabric API 类型测试、普通模块消费、单 JAR 合并与 fresh clone 构建全部通过；见 RFM-004 报告。仅 official/no-mixin 空骨架，不是运行时 API 或业务验收 |
| RFM-005 Dedicated Server CI smoke | 本地脚本与工作流完成；**远端 CI 未执行** | 本地真实 Fabric 服务端启动/RIMS 日志/状态查询/正常退出；全新本地 clone 构建产物又在新测试服务器启动通过。GitHub Actions YAML 用 PyYAML 校验，但未推送故不标为远端 CI 通过 |
| RFM-006 模块边界 | 自动门禁通过 + 负向拒绝通过 | 6 条声明 project 边全部允许；临时注入 services -> persistence 时退码 1 并报告 FORBIDDEN；源码已还原。尚无 ArchUnit/字节码级检查、无正式游戏模块 |

## 最终构建与产物

- 命令：`./gradlew clean build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain`；主工作树 `BUILD SUCCESSFUL in 11s`，configuration cache reused。
- 从本地仓库 `git clone --no-local --branch fabric/rewrite --single-branch` 到新目录 `_rfm005_clean_checkout_20261230`，HEAD `03cad777`，38 个受控文件；在 clone 中运行同样命令（clean build + 边界 + 打包）`BUILD SUCCESSFUL in 18s`，exit 0，25 tasks（19 executed, 6 up-to-date）。依赖来自本机既有 Gradle 缓存，未宣称空依赖缓存/干净操作系统 runner。
- 单测共 4/4：`RimsIdentityTest` 2（含真实调用 `Identifier.fromNamespaceAndPath`）、`FabricApiTypeAvailabilityTest` 1、`RimsCoreTest` 1。
- 产物：`rims-0.1.0-m0.jar`，6392 bytes，SHA-256 `e5cf6a3f7fc3905fe961f95b89d666a01b25d09785278754d1d4e1343df9800f`。主树、fresh clone 与测试服安装件 SHA 一致；核心 ZIP 6 个自有 class，唯一 fabric.mod.json，无嵌套 JAR。
- 打包证据：[m0-packaging-report.json](evidence/m0-packaging-report.json)、[m0-packaging-report.md](evidence/m0-packaging-report.md)。

## Dedicated Server 回归

- 在原隔离测试目录用新 JAR 重跑 `run_dedicated_smoke.py`：PASS，ready 9.867s，返回 26.4.1/protocol 779，exit 0。证据更新于 [m0-dedicated-smoke-report.json](evidence/m0-dedicated-smoke-report.json)、[m0-dedicated-console.log](evidence/m0-dedicated-console.log)。
- 全新 clone `_rfm005_clean_checkout_20261230` 的构建产物复制到新目录 `_rfm005_fresh_server_20261230/mods/` 并重新从官方下载 Fabric API 0.170.1+26.4.1 与 launcher；该服务器配置显式 `white-list=false`。首次启动因误用默认 Java17 报 `UnsupportedClassVersionError class file version 69.0`；失败进程随后已退出，在同一新建目录用已核验的 JDK25 重跑成功（ready 13.231s，Done 1.692s，Loader 确认 rims 0.1.0-m0，RIMS 初始化日志，协议状态 26.4.1/779，exit 0）。该目录的库下载在首次失败尝试时已部分完成，非完整冷下载耗时；失败也证明必须固定 JDK25。证据：[新服务端报告](evidence/rfm005-fresh-server-smoke-report.json)、[控制台日志](evidence/rfm005-fresh-server-console.log)，退出时端口无监听。
- 最终 JAR 未重新请负责人做客户端交互登录；真实登录证据见 BUILD_BASELINE §3.1（前一产物 `110ee387…`；本次为新增纯方法/测试与构建门禁后的回归烟雾）。

## RFM-004 关键修复记录

1. Loom 1.20.2 下带 configuration cache 的 `processResources` 引用 `project.version` 曾失败；捕获局部字符串后通过。
2. 让普通子项目消费 Loom 项目的 `api fabric-api` 时，初次因根仓库只列 Maven Central 而无法解析；在根 `allprojects.repositories` 加官方 Fabric Maven 后通过。
3. `rims-data` 不需要 API 依赖，已移除，实际声明边由 7 条变为 6 条。

## 下一步

Phase 1 仅剩真实 GitHub Actions 运行结果与更广的高级打包场景未验证；用户未批准推送，故不执行。任何 Phase 3（RFM-015+）仍被 RFM-007..014 阻塞；下一步进入 Phase 2 的独立 Spike 分支，逐项产出可复现测试/日志/限制/决策，不把本报告当运行时验收。
