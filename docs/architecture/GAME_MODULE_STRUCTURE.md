# RIMS 游戏模块结构（旧数据包增量迁移骨架）

- 状态：可开发的模块骨架；分支 `feat/game-module-structure`。
- 目标：把停滞的旧数据包玩法拆成独立 Gradle 游戏模块，让各玩法可以继续写代码、写自动测试、独立构建，不再等待 RFM-010/011 安全门禁或整套生命周期完成。
- 当前不是可玩游戏运行时：每个模块目前只有边界 marker 类，尚未接入 Fabric 命令/事件，也尚未打进正式 JAR；本步骤只先建立目录、依赖规则与并行开发入口。

## 1. 模块映射

| 旧数据包 namespace | Gradle 模块 | Java 根包 | 当前内容 |
|---|---|---|---|
| `bridge` | `:modules:games:bridge` | `io.github.shir0tak1na.rims.games.bridge` | `BridgeGameModule` marker |
| `colorparty` | `:modules:games:colorparty` | `io.github.shir0tak1na.rims.games.colorparty` | `ColorPartyGameModule` marker |
| `duel` | `:modules:games:duel` | `io.github.shir0tak1na.rims.games.duel` | `DuelGameModule` marker |
| `fbo` | `:modules:games:fbo` | `io.github.shir0tak1na.rims.games.fbo` | `FboGameModule` marker |
| `opencase` | `:modules:games:opencase` | `io.github.shir0tak1na.rims.games.opencase` | `OpenCaseGameModule` marker |
| `pit` | `:modules:games:pit` | `io.github.shir0tak1na.rims.games.pit` | `PitGameModule` marker |
| `pubb` | `:modules:games:pubb` | `io.github.shir0tak1na.rims.games.pubb` | `PubbGameModule` marker |
| `swon` | `:modules:games:swon` | `io.github.shir0tak1na.rims.games.swon` | `SwonGameModule` marker |
| `trace` | `:modules:games:trace` | `io.github.shir0tak1na.rims.games.trace` | `TraceGameModule` marker |

旧数据包的 `rims`、`minecraft`、`probe`、`rims_probe` 等通用/探针命名空间不属于单一玩法，保留在平台与诊断范畴；旧 `data/` 文件仍冻结在 `main`，没有复制/改写成伪装成迁移完成的运行时代码。

## 2. 边界规则

1. 每个游戏一个独立模块；只允许依赖 `:modules:rims-api` 的公共契约，禁止依赖 `rims-core`、`rims-services`、`rims-persistence`、`rims-data` 或其他游戏模块。
2. 游戏模块不得自己注册 Fabric 入口点、拼接第二份正式 JAR、访问持久化实现或跨模块引用具体类；平台依赖通过 `rims-api` 暴露。
3. 平台/生命周期能力（线程调度、玩家恢复、维度租约、reset）由公共 API/运行时提供；游戏作者可先迁移纯逻辑、规则、状态机与自动测试，不因底层风险 Spike 未收口而停写玩法。
4. 游戏需要的新公共能力先以最小接口进入 `rims-api` 评审；不要游戏间直接调用彼此实现。
5. `rims-core` 是未来唯一装配根；游戏模块何时打进正式 JAR、如何注册与隔离，需单独集成步骤，本骨架不改变正式 JAR 的 64 个 class、哈希或运行时行为。

## 3. 构建与门禁

- 独立构建：`./gradlew :modules:games:bridge:build`（或任一 `:modules:games:<name>`）。首次只是边界 marker 编译，后续玩法源码/测试直接放在该模块 `src/main/java`、`src/test/java`。
- 边界门禁 `verifyModuleBoundaries` 现在检查 **16 条声明边**：原 7 条平台边 + 9 条 `games:<name> -> rims-api`；`core` 不依赖任何游戏模块。
- 全量 `clean build verifyModuleBoundaries verifyPackaging` 仍通过，生产 92 项测试与正式 JAR 保持不变；游戏模块暂无运行逻辑/玩法测试，不能把骨架当成玩法已实现。

## 4. 下一步（按玩法并行，而非继续等协议）

1. 选一个玩法模块（建议先 `duel` 或 `bridge` 小范围）定义所需的最小公共 API：玩家/队伍/计分板/回合事件/物品行为；不要把全部平台一次性抽象完。
2. 在游戏模块内直接写规则逻辑与 JUnit 测试；先做到逻辑独立可测，再用 `rims-core` 做薄的 Fabric 命令/事件适配。
3. 同步为旧数据包作者提供对应模块的编写入口与示例；旧函数逐个迁移，不要求一次性搬完。
4. 隔离/生命周期/玩家恢复等底层能力后接；单实例/开发模式可以先让玩法跑起来，但不宣称生产已安全。
