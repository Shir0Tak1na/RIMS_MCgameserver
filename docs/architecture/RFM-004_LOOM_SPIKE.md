# RFM-004 — Loom 多项目打包 Spike 记录

- 日期：2026-12-30
- 试验代码：`bef1b2cce1e867645817d90f0e19c9bb5148561da68273aeff09fe2c5ddb522e`（`fabric/rewrite` 本地）
- 目标组合：MC 26.4.1 / Java 25 / Gradle 9.9.4 / Loom 1.20.2 / Loader 0.20.1 / Fabric API 0.170.1+26.4.1
- **结论状态：`Validated`（仅 M0 切片）；完整 RFM-004：`Inconclusive`，不得据此宣布 RFM-004/RFM-005 关闭或放行 Phase 3。**

## 1. Goal / Non-goals

目标：用真实 Loom 构建确认一个多项目 RIMS 能产出**一个可安装、元数据正确、类合并且无旧数据包运行时**的 JAR，并在真实 Dedicated Server 加载启动。

非目标：本阶段不实现游戏/服务/持久化，不做资源包，不测试客户端 Mod 分发，不试验全部映射体系，不宣称未测的第三方多加载器能力。

## 2. 试验方案与结果

| 验证项 | 做法 | 结果 | 证据/限制 |
|---|---|---|---|
| 目标版本与 Loom 插件 | 模板候选为 `1.20-SNAPSHOT`；查官方 Maven metadata 后改钉 release `1.20.2`，Gradle 9.9.4 运行于 JDK 25 | PASS | `BUILD SUCCESSFUL`；最终 JAR manifest `Fabric-Loom-Version: 1.20.2` |
| `implementation project(...)` 编译核心 | `rims-core` 通过 `implementation project(':modules:rims-api')` 等消费四个兄弟项目；核心类调用各 marker 的实际方法，而非仅内联常量 | PASS | `compileJava` 成功；运行日志打印全部四个模块，说明类真实可加载 |
| 资源/元数据展开 | `processResources` 展开 `fabric.mod.json` 的 `${version}`；禁用 sources JAR 变体 | PASS（修复一次配置缓存错误后） | 第一次 clean build 在 `processResources` 报 `Invocation of 'project' references a Gradle script object ... unsupported with configuration cache`；将版本捕获为配置期局部值后，带 configuration cache 的 clean build 通过 |
| 最终类合并 | 核心 `jar` 任务把四个 `java-library` 子项目 `sourceSets.main.output` 加入自身 JAR；Loom 对唯一 `rims` 项目生成官方命名 manifest | PASS（当前纯 Java 模块） | ZIP 校验通过；8 个文件条目，其中 6 个 class；有 core、api、services、persistence、data；单 JAR 6296 bytes |
| 唯一 Mod 元数据 | 检查 JAR 所有 `fabric.mod.json` 名称，根目录恰好一个；无嵌套 JAR；无旧模板类/旧 `.mcfunction` | PASS | `tools/ci/verify_packaging.py`；核心版本 `0.1.0-m0`、id `rims`、environment `server`、仅 main entrypoint `io.github.shir0tak1na.rims.core.RimsCore` |
| 服务端入口发现与初始化 | 把这个 JAR 和官方 Fabric API 放入隔离生产式 dedicated server `mods/`，不通过 Gradle dev run | PASS | Loader 日志列出 `rims 0.1.0-m0`；`RimsCore.onInitialize` 输出模块标记日志；详见 BUILD_BASELINE 与原始控制台日志 |
| 资源包是否独立构建 | M0 无模型/纹理/资源包产物 | 不适用（未验证） | 不把无关资源包打包进 Mod JAR；后续 Spike 处理 |
| 构建依赖图 | `runtimeClasspath` 查看 | PASS（仅依赖方向） | 核心直接含 Loader/API 与四个自有项目；api 无运行时项目依赖；services/persistence/data 各自仅 → api；未见反向依赖/循环 |
| Loom 应用于拥有 Minecraft 类型的兄弟子项目 | 本次未实施；四个兄弟模块是 `java-library`，只有 core 应用 Loom | **未验证** | 尚未试验各子项目都应用 Loom 时 `implementation project`、命名元素/变体、`namedElements` 或替代方案；也未在 API 编译样例 `net.minecraft.*` 类型 |
| Mixin、access widener、客户端源集、数据生成、reobf 差异 | 没有使用或生成 | 未验证 | M0 完全服务端且无 Mixin；官方命名空间下 manifest 由 Loom 生成，不能外推其它版本 |

## 3. 当前可靠做法（限定 M0）

1. 根项目 `rims` 负责共同 group/version、Java toolchain 25、repositories、测试平台和验证入口。
2. 仅 `modules/rims-core` 应用 Loom；所有第三方 Minecraft/Fabric 依赖由 core 声明。Loom 1.20.2 在 MC 26.4.1 上的当前 `jar` 任务输出即带 `Fabric-*` manifest 的可安装 JAR；任务列表没有单独的 `remapJar`，因此验证任务依赖 `:modules:rims-core:jar`。
3. 纯 Java 兄弟模块不各自产出 Mod；core `jar` 合并其类输出，且 Maven/其它分类器 JAR 不进入 `build/libs`，避免误装第二个产物。
4. 打包门禁必须在真实检查到 core 类和唯一元数据后才返回 0；不能只看 `BUILD SUCCESSFUL`。

## 4. 决策与后续

- M0 决策：保留边界清晰的 Gradle 子项目，但当前仅 core 接触 Loom/Minecraft 编译。这个方案对 M0 空 Mod 已验证，并为将来把纯逻辑 API 留给非 Loom 模块保留了可行路径。
- **阻塞完整 RFM-004 的问题**：至少部分 `rims-api`/game 模块将来需要 Minecraft/Fabric 公共类型（规格 §4.2 允许）。必须在 Phase 3 前另开 Spike，或在同一分支扩展测试，实际验证这些模块的 Loom 配置与单 JAR 合并；若失败，记录 `Rejected + Alternative` 并更新 ADR。
- 目前不声称多项目 Loom“天然自动合并”。事实是本仓库显式配置了类合并并验证了它。
- 复现命令与证据：[BUILD_BASELINE.md](BUILD_BASELINE.md)、[工具脚本](../../tools/ci/verify_packaging.py)、[运行证据](evidence/m0-packaging-report.md)。
