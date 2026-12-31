# RIMS Fabric Server Mod

R.I.M.S 的 Fabric 服务端模组工作树。旧 Datapack 已冻结为历史基线；`fabric/rewrite` 从空历史开始，不加载旧 `.mcfunction`、scoreboard 或 storage。

## 当前状态（2026-12-30，手写物品定义与身份 v1 本地实现，已完成首轮真实客户端实测）

- 本地集成分支 `fabric/rewrite`（orphan，仅本地）；旧 `main`、`origin/main` 与本地冻结 tag 均未动，仍无 push / 远端 tag。
- **手写物品定义与身份 v1（Item Authoring v1）已落地**：严格 UTF-8 JSON 作者格式、目录读取与定位诊断、原版载体解析与不可变物品目录、带类型/长度约束的每堆属性字符串、原版组件写入和三态身份校验。`config/rims/items` 首次不存在时落盘三个可编辑示例；服务器启动及 op 等级 2 的 `/rimsitem reload` 全量校验后原子发布，坏编辑保留旧目录。`/rimsitem inspect | list | give <id> [count] | reload` 供诊断；**行为仅 `none`，没有技能/发射/消耗等玩法效果**。详见 [Item Authoring v1 规范](docs/architecture/ITEM_AUTHORING_V1.md)。
- 最终生产门禁通过：**92/92 测试**，0 失败/错误/跳过（api 46、data 30、services 9、core 7）；RFM-006 OK 7 条声明依赖边；打包 80 项检查全通过、64 个自有 class、错误 0。最终产物 `rims-0.1.0-m0.jar`（版本字符串未提升）：**108,854 bytes，SHA-256 `22c39528781070731de0d835c8c21708c2da2f93e88240c40d8a64db1ce75285`**，69 个文件条目；取代 33,176-byte `c555af6d…` 契约构建。记录见 [手写物品 v1 证据摘要](docs/architecture/evidence/item-authoring-v1-evidence.txt)。
- 最终 JAR 装入隔离测试服并用 Java 25 跑真实 Fabric Dedicated Server：烟雾 **PASS**，ready 12.197s、状态 MC 26.4.1 无玩家、11 项检查通过、`stop` 退码 0。日志观察到首次安装三份示例并发布 `generation=1, definitions=3, filesRead=3`；随后控制台执行 `rimsitem list`、`rimsitem reload`（generation 2、3 定义）和帮助均成功。[烟雾报告](docs/architecture/evidence/item-authoring-v1-dedicated-smoke-report.json)、[控制台命令日志](docs/architecture/evidence/item-authoring-v1-command-console.log)。
- **真实客户端实测（同一最终 JAR，SHA-256 `22c39528…`）**：负责人用现有 MC 26.4.1 客户端登录隔离服，控制台记录 `Sh1noMio` 加入（20:05:34）。负责人回报 `Finished` 后，通过服务端控制台读取该在线玩家 Inventory，确认快捷栏槽位 `9b` 存在由 RIMS 生成的 `rims:pubb/emt_launcher`：原版 `minecraft:paper`、数量 1、显示名 `EMT 发射器`、两行 lore、`max_stack_size=1`，以及 `rims:item` 自定义数据 `schema=1, id=rims:pubb/emt_launcher, attributes={charge:"3", cooldown:"20"}`。这是真实客户端收到 RIMS 创造物品的直接证据；未捕获玩家聊天栏里的 `inspect` 文本，也未实机逐项验证另外两个物品或错误分支。随后 `stop` 正常退码 0，端口无监听。[实机客户端原始日志](docs/architecture/evidence/item-authoring-v1-live-client-console.log)、[实机证据说明](docs/architecture/evidence/item-authoring-v1-live-client-evidence.txt)。
- 上一步 **Runtime Data Contracts v1** 仍保留于 `rims-api/api/runtime`（43 项契约测试继续随全量门禁通过）：[规范](docs/architecture/RUNTIME_DATA_CONTRACTS_V1.md)、[冻结证据](docs/architecture/evidence/runtime-data-v1-evidence.txt)。其 artifact `c555af6d…` 已被本次取代；本版手写物品目录**未接入** `DefinitionRegistry`/`DefinitionBundle`/`LootCatalog`，存储身份也不等于完整 `RuntimeDataVersion`。
- 独立 RFM-013 原型保留在 `spike/rfm-013-version-pinning` @ `380e1fd5`（18 项专项测试，不进生产构建）；RFM-012 实验包保留在 `spike/rfm-012-item-identity` @ `635906cf`，其源码未复制进本生产实现。正式产物内无旧 mcfunction/scoreboard、无 Mixin/access widener；无自动文件监听、游戏实例生命周期、LootService、地图/完整目录派生或 Phase 3 业务。**这些验证不等于剩余 Phase 2 风险已关闭，Phase 3 继续禁止。**
- **RFM-010 Arena Spatial Ownership Spike（仅独立本地分支 `spike/rfm-010-arena-ownership`，未合并）**：第一层纯 Java 空间内核 12/12；第二层 Loom Fabric 诊断 JAR `11ef4158…9a1d` 实测真实私人 ChunkTicket：同维度 A/B 与负坐标 C 各加载精确25/25区块列、A/B单边释放幂等且不影响其他 Arena、保留 C active优雅重启后空租约无 ticketed chunks 泄漏。**整体仍 `Inconclusive`**：早期 B 坐标(120,100)生成停滞原因未明，实体/弹射物/爆炸跨边界、真实方块重置、持久/硬杀票与性能未验证；不解锁 RFM-011。详见 [RFM-010 报告](docs/spikes/RFM-010_ARENA_OWNERSHIP.md)、[Layer2 补充](docs/spikes/RFM-010_LAYER2_TICKETS.md)、[阶段证据](docs/spikes/evidence/rfm010-evidence.txt)。
- **RFM-010 跨边界补充（诊断补充）**：halo半径5实验 JAR `20a85016…8ef2` 在真实玩家在场实体 tick 下确认：同一 Armor Stand 跨界 owner alpha↔unowned；移动雪球位置 alpha→unowned 但 vanilla 物理不停止；TNT 在 A 内爆炸杀死界外 unowned 盔甲架（至少6.5格）。空间索引仅逻辑归属，非物理隔离；需事件守卫/取消/过滤或 padding。无玩家时私人 ticket 加载区块但雪球不移动，加载≠实体 tick。整体仍 `Inconclusive`。详见 [跨边界报告](docs/spikes/RFM-010_BOUNDARY_PROBES.md)、[日志](docs/spikes/evidence/rfm010-boundary-halo5.log)。
- **RFM-010 最小事件守卫补充（同分支本地诊断，未合并）**：诊断 JAR `cbec7349…b6c`。守卫仅对带 `rims_probe` 标签的诊断实体生效：首轮 JAR `f021c517…6ef8` 中，ArmorStand id35 越界后被拉回、owner 恢复 alpha（日志 `attempted` 字段为回拉后误读，实际越界由 `currentOwner=unowned` 证明）；雪球 id36 在 `x=1648.305` 越界后被 `discard()`。最终加 `damage_seen` 诊断的 JAR 中，A 内 TNT 对 alpha Cow#42 的伤害 33.48 未被取消，对 unowned Cow#43 的伤害 18.61 被 `ALLOW_DAMAGE` 取消，后者以 health10 存活；但 **ArmorStand 绕过该 damage 事件**仍被炸死，方块破坏、普通实体通用守卫均未实现。整体 RFM-010 仍 `Inconclusive`。详见 [事件守卫报告](docs/spikes/RFM-010_EVENT_GUARDS.md)、[原始日志](docs/spikes/evidence/rfm010-guard-live.log)。
- Phase 1 历史门禁仍有效：RFM-004 限定范围 Loom 多项目/真实 `Identifier` 类型已验证；RFM-006 负向注入曾被拒。GitHub Actions 未推送、未远端执行，其他高级场景未测。

## 文档

- [Item Authoring v1 正式规范](docs/architecture/ITEM_AUTHORING_V1.md)
- [Item Authoring v1 本地验证证据摘要](docs/architecture/evidence/item-authoring-v1-evidence.txt)
- [Runtime Data Contracts v1 正式规范](docs/architecture/RUNTIME_DATA_CONTRACTS_V1.md)
- [Runtime Data Contracts v1 冻结证据摘要](docs/architecture/evidence/runtime-data-v1-evidence.txt)
- [Phase 1 状态与历史证据](docs/architecture/PHASE1_STATUS.md)
- [RFM-013 版本固定原型报告（独立分支历史）](docs/spikes/RFM-013_VERSION_PINNING.md)
- [模块依赖规则（RFM-006）](docs/architecture/MODULE_DEPENDENCY_RULES.md)
- [RFM-004 Loom 多项目打包 Spike](docs/architecture/RFM-004_LOOM_SPIKE.md)
- [构建基线](docs/architecture/BUILD_BASELINE.md)
- [旧 Datapack 本地冻结记录](docs/legacy/LEGACY_FREEZE.md)
- [本地构建、服务器与候选 CI 最小复现](docs/operations/LOCAL_BUILD_AND_SERVER.md)

## 一键本地门禁

```bash
export JAVA_HOME='/d/MovedFromC/.vscode/extensions/redhat.java-1.59.0-win32-x64/jre/25.0.5.1-win32-x86_64'
export PATH="$JAVA_HOME/bin:$PATH"
cd _rims_repo
./gradlew clean build verifyModuleBoundaries verifyPackaging --no-daemon --console=plain
```

若 Windows Gradle Exec 解析不到 `python`（App Execution Alias），将 `RIMS_PYTHON` 设为真实 `python.exe` 绝对路径或追加 `-PrimsPython=...`；它只供本地门禁脚本使用，不是 Mod 运行时依赖。

## 分支与远端约束

```text
main                           = 旧 Datapack（7f72172b，本地 tag 冻结，原样保留）
fabric/rewrite                 = 新 Fabric 产品历史（当前检出，含 Runtime Data Contracts v1 与 Item Authoring v1，全部本地）
spike/rfm-013-version-pinning  = 独立本地 RFM-013 原型（380e1fd5，不并入生产构建）
spike/rfm-012-item-identity    = 独立本地 RFM-012 实验包（635906cf，不经正式构建打包）
```

在总负责人明确批准推送前，不 push、不创建远端 tag。`E:\githubREPO\rims_fabric_construct` 既有模板仅参考，未修改。
