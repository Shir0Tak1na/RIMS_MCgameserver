# RIMS 模块依赖边界（RFM-006）

## 规则

- 唯一装配根是 `:modules:rims-core`；它可依赖所有自有运行时模块，任何自有模块不得依赖 core。
- `:modules:rims-api` 是公共契约，不得依赖任何自有项目；可按冻结版本使用 Minecraft/Fabric API 公共类型。
- `:modules:rims-services` 只可依赖 `rims-api`；`:modules:rims-persistence` 只可依赖 `rims-api`；二者不得互相依赖或依赖具体游戏。
- `:modules:rims-data` 是静态数据与作者输入纯 Java 读取器，只可依赖 `rims-api`；不得依赖 core/services/persistence 或具体游戏，不持有运行时可变状态。
- 未来 `:modules:games:*` 只可依赖 `rims-api`，不得依赖 core/services/persistence 实现或其他游戏。
- 模块不得直接操作文件/数据库；持久化实现只属于 persistence，由 core 装配。

## 自动化门禁

根任务 `verifyModuleBoundaries` 在 Gradle `projectsEvaluated` 后收集所有子项目所有 configuration 的 `ProjectDependency`，检查每条声明边的方向，不依赖类名反射，也不会自动放行未知模块。CI/本地命令显式执行该任务。

### 正向结果（2026-12-31，v3.2 §7 文档对齐）

```text
RIMS_DEPENDENCY ALLOWED :modules:rims-core -> :modules:rims-api [implementation]
RIMS_DEPENDENCY ALLOWED :modules:rims-core -> :modules:rims-services [implementation]
RIMS_DEPENDENCY ALLOWED :modules:rims-core -> :modules:rims-persistence [implementation]
RIMS_DEPENDENCY ALLOWED :modules:rims-core -> :modules:rims-data [implementation]
RIMS_DEPENDENCY ALLOWED :modules:rims-data -> :modules:rims-api [implementation]
RIMS_DEPENDENCY ALLOWED :modules:rims-persistence -> :modules:rims-api [implementation]
RIMS_DEPENDENCY ALLOWED :modules:rims-services -> :modules:rims-api [implementation]
RFM-006 OK: 7 declared project dependency edges checked.
```

实际方向为：core 以 `implementation` 向 api、services、persistence、data 各一条（4 条）；data、persistence、services 各以 `implementation` 依赖 api（3 条），共 7 条。第7条是手写物品解析/加载进入 `rims-data` 后新增的 `data -> api`；旧的“rims-data 不依赖任何自有项目”规则记录已由本节更正。2026-12-31 运行 `./gradlew verifyModuleBoundaries --no-daemon --console=plain`（JDK25）实际输出以上7条 ALLOWED 与 `BUILD SUCCESSFUL`。

### 负向结果

临时向 `rims-services/build.gradle` 注入 `implementation project(':modules:rims-persistence')`：`verifyModuleBoundaries` 退出码 **1**，报告 `FORBIDDEN :modules:rims-services -> :modules:rims-persistence [implementation]` 和 `RFM-006 module dependency violation(s)`；随后还原，工作树无该依赖。

## 命名约定

- 公共包前缀 `io.github.shir0tak1na.rims.<模块>`：api/services/persistence/data/core 对应模块。
- 纯 Java 核心不混用 Yarn/Mojang 名称；Minecraft 类型全部使用 Loom official namespace。
- Mod ID/namespace `rims`；公共稳定标识通过 `RimsIdentity` 生成，不靠显示名称/Lore。

## 未覆盖

- 此任务是 Gradle 声明依赖图门禁，不是 ArchUnit 字节码/反射黑名单；不检查类方法级引用或第三方库许可。后续可加字节码依赖检查（RFM-006 扩展）。
- 不验证运行时服务隔离、GameContext 或实例状态；这些属于 Phase 2/3 的 RFM-008 等。
