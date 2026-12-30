# RFM-004 — Loom 多项目打包 Spike 记录

- 日期：2026-12-30
- 代码：`03cad777e19763f5dd4ba29d93a4016c73ad1ccd0aa832b1219eea4b9580a428`（`fabric/rewrite`，之前为纯 Java 方案 `bef1b2cc`）
- 目标组合：MC 26.4.1 / Java 25 / Gradle 9.9.4 / Loom 1.20.2 / Loader 0.20.1 / Fabric API 0.170.1+26.4.1
- **结论：`Validated`，范围限定为本报告 §2 所列的服务端多项目空骨架打包；不是任何 Fabric 运行时 API 的兼容性证明，也不代表 RFM-007..014 或 Phase 3 通过。**

## 1. Goal / Non-goals

目标：让拥有 Minecraft/Fabric 公共类型的兄弟模块参与真实 Loom 多项目构建，确认最终只产出一个含全部自有类、仅一个 Mod 元数据且能在真实 Dedicated Server 启动的 JAR。

非目标：不实现业务；不测试 Mixin、access widener、客户端源集、数据生成、资源包、其他映射体系或第三方插件协议。

## 2. 实测矩阵

| 验证项 | 实测 | 结果 |
|---|---|---|
| Loom 版本 | 模板 `1.20-SNAPSHOT` 改用官方 Maven metadata release `1.20.2` | PASS：manifest `Fabric-Loom-Version: 1.20.2` |
| 仅核心 Loom，纯 Java 兄弟模块 | 初始方案 `bef1b2cc`：api/services/persistence/data 是 `java-library`，core 合并其输出 | PASS：证明 M0 最小骨架；但未覆盖 Minecraft 类型子模块，故当时不关闭 RFM-004 |
| **Minecraft 类型子模块应用 Loom** | `rims-api` 同时应用 `java-library` + `net.fabricmc.fabric-loom`，声明同一固定版本的 `minecraft`、`fabric-loader`、`fabric-api` | PASS：`rims-api:compileJava` 成功 |
| 子模块公开真实 Minecraft 类型 | `RimsIdentity.identifier(String)` 返回 `net.minecraft.resources.Identifier`，调用 `Identifier.fromNamespaceAndPath`；`RimsIdentityTest` 实际执行并断言 namespace/id | PASS：字节码为 `public static net.minecraft.resources.Identifier identifier(java.lang.String)`，引用 `net/minecraft/resources/Identifier.fromNamespaceAndPath`；2/2 API identity 测试通过 |
| Fabric API 公共类型可见 | `FabricApiTypeAvailabilityTest` 编译并加载 `net.fabricmc.fabric.api.event.Event`、`net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents` | PASS：1/1 测试通过 |
| 纯 Java 模块消费 Loom API 项目 | `rims-services`/`rims-persistence` 仍用 `implementation project(':modules:rims-api')`；`rims-data` 去除不必要的 API 依赖保持独立 | PASS：全量编译；首次失败是根仓库未给普通子项目配置 Fabric Maven，添加官方 `https://maven.fabricmc.net/` 后解决，不是映射错误 |
| 核心 `implementation project(...)` 消费 Loom 子项目 | `rims-core` 也应用 Loom 并依赖 api/services/persistence/data；RimsCore 运行时调用各 marker 方法 | PASS：核心编译、单测、服务端初始化均通过 |
| 单 JAR 合并与元数据 | core `jar` 显式合并四个模块 classes；禁用多分类器误导；打包门禁遍历 ZIP | PASS：唯一 `rims-0.1.0-m0.jar` 6392 bytes，6 个自有 `.class`（含带 `Identifier` 方法的新 API），唯一根 `fabric.mod.json`，无嵌套 JAR/旧运行时 |
| 映射一致性 | 全部 Loom 项目继承同一 `loom_version=1.20.2` 和同一 Minecraft 依赖；manifest `Fabric-Mapping-Namespace: official` | PASS（official namespace 范围内）；Yarn/其它映射未测 |
| 真实服务端 | 新 JAR 重跑隔离 Dedicated Server 烟雾；并从 commit `03cad777` 的全新本地 clone 构建，再放入**全新空服务端目录**启动 | PASS：Loader 列 `rims 0.1.0-m0`，RIMS 初始化日志出现，协议状态 26.4.1/779，退出码 0；详见 [Phase 1 状态](PHASE1_STATUS.md) |
| 资源包独立构建 | M0 不产资源包 | 未验证，不阻塞本表打包目标 |

## 3. 采用方案（Decision）

1. 根项目统一 group/version、Java toolchain 25、测试平台和仓库；所有 Java 子项目都能从同一列表声明，不靠反射或隐藏 classpath 技巧。
2. **拥有/暴露 Minecraft 或 Fabric 公共类型的模块在自己的 Gradle 子项目中应用同一 Loom 版本并声明同一套固定依赖**。当前 `rims-core`、`rims-api` 应用 Loom；`rims-services`、`rims-persistence`、`rims-data` 暂为普通 `java-library`，通过 project 依赖消费 API。若未来它们直接引用 MC 类型，应同样显式应用 Loom，而不是从 core 反向借 classpath。
3. `rims-api` 可 `api` 暴露 Fabric API 依赖并公开 MC 返回类型；`rims-data` 不依赖 API/core，仅静态数据与 marker。
4. `rims-core` 是唯一装配/Mod 元数据项目；四个自有模块输出合并进其 `jar`，第三方依赖保持外部。
5. 根 `verifyPackaging` + `verifyModuleBoundaries` 必须与构建一起通过，不能只看 `BUILD SUCCESSFUL`。

## 4. 限制与后续

- 仍只验证 official namespace、无 Mixin/AW；如后续引入需重新 Spike。
- 全依赖缓存热的本地环境，非干净 runner；远端 CI 未执行。
- 本 Spike 不含业务 API 冻结；`RimsIdentity.identifier` 是标识转换边界，不代表其他公共服务契约已设计。
