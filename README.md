# RIMS Fabric Server Mod

R.I.M.S 的 Fabric 服务端模组工作树。旧 Datapack 已冻结为历史基线；`fabric/rewrite` 从空历史开始，不加载旧 `.mcfunction`、scoreboard 或 storage。

## 当前状态（2026-12-31，v3.2 审查稿入库；生产证据仍为物品 v1 快照）
- **治理基线（v3.2 Review Candidate，非正式归档完成）**：负责人提供的三份 v3.2 修订文件已原文入库：[治理索引](docs/governance/README.md)、[实施规格 v3.2](docs/governance/RIMS_Fabric_Implementation_Specification_v3.2.md)、[路线图 v3.2](docs/governance/RIMS_Fabric_Migration_ADR_Roadmap_v3.2.md)、[Phase 0–2 状态矩阵 v3.2](docs/governance/RIMS_Fabric_Phase_0-2_Status_Matrix_v3.2.md)。**正式归档阻塞：v2.3 实施规格原文、v2.3 路线图原文与 Engineering Plan v1.1 尚未提供；v3.2 是增量修订，不替代 v2.3 全文，不能宣称完整规范基线已入库。**
- **PUBB 干扰武器 6/6 已移植（开发分支 `feat/pubb-migration`，未 push）**：污染/侵蚀/整理大师/麒麟弓/腐化/除你武器已统一为 `rims:interfere_*`，并按冻结数据包恢复单件语义、淡灰色玻璃板、12 次随机单对交换与 40 格麒麟扫描；六份作者定义随 starter pack 首次落盘。全量门禁通过、打包验证 PASS；两名真实玩家已实机验证六件武器全部触发（含 v1.1 附魔/不可破坏/耐久组件）。缺口（战利品池与 tick 调度器）见 [PUBB 迁移状态](docs/architecture/PUBB_MIGRATION_STATUS.md)。
- **模块化游戏骨架（开发分支 `feat/game-module-structure`）**：新增 9 个独立 Gradle 游戏模块（bridge/colorparty/duel/fbo/opencase/pit/pubb/swon/trace），每个只依赖 `rims-api`，玩法作者可独立编译、写代码与测试；当前仅为边界 marker，不改变正式 JAR，也尚不是可玩游戏运行时。详见 [游戏模块结构](docs/architecture/GAME_MODULE_STRUCTURE.md)。
- **当前门禁判断**：Phase 3 继续 **CLOSED**。按状态矩阵，报告自评与独立复核、正式 Issue 状态分离：RFM-007/013 自评限定范围通过待复核；RFM-008 因 Chat 缺测不能完整结项；RFM-009 原 per-instance lease 被否定、替代方案待 Spike 级验证；RFM-010 `Inconclusive`；RFM-011 仅 `Scoped Validated` 且依赖 010；RFM-012 限定假设已验证但未完整结项；RFM-014 未开始。生产分支保留 Runtime Data Contracts v1 与 Item Authoring v1，但不视为 RFM-012/013 完整通过，也不继续扩张未验证依赖的生产功能。下方条目为既有生产验证证据，不覆盖状态矩阵。

- 本地集成分支 `fabric/rewrite`（orphan，已推送至 `origin/fabric/rewrite` 供远程审查）；旧 `main`、`origin/main` 与本地冻结 tag 均未动，无远端 tag。
- **手写物品定义与身份 v1（Item Authoring v1）已落地**：严格 UTF-8 JSON 作者格式、目录读取与定位诊断、原版载体解析与不可变物品目录、带类型/长度约束的每堆属性字符串、原版组件写入和三态身份校验。`config/rims/items` 首次不存在时落盘三个可编辑示例；服务器启动及 op 等级 2 的 `/rimsitem reload` 全量校验后原子发布，坏编辑保留旧目录。`/rimsitem inspect | list | give <id> [count] | reload` 供诊断；**行为仅 `none`，没有技能/发射/消耗等玩法效果**。详见 [Item Authoring v1 规范](docs/architecture/ITEM_AUTHORING_V1.md)。
- 最终生产门禁通过：**92/92 测试**，0 失败/错误/跳过（api 46、data 30、services 9、core 7）；RFM-006 OK 7 条声明依赖边；打包 80 项检查全通过、64 个自有 class、错误 0。最终产物 `rims-0.1.0-m0.jar`（版本字符串未提升）：**108,854 bytes，SHA-256 `22c39528781070731de0d835c8c21708c2da2f93e88240c40d8a64db1ce75285`**，69 个文件条目；取代 33,176-byte `c555af6d…` 契约构建。记录见 [手写物品 v1 证据摘要](docs/architecture/evidence/item-authoring-v1-evidence.txt)。
- 最终 JAR 装入隔离测试服并用 Java 25 跑真实 Fabric Dedicated Server：烟雾 **PASS**，ready 12.197s、状态 MC 26.4.1 无玩家、11 项检查通过、`stop` 退码 0。日志观察到首次安装三份示例并发布 `generation=1, definitions=3, filesRead=3`；随后控制台执行 `rimsitem list`、`rimsitem reload`（generation 2、3 定义）和帮助均成功。[烟雾报告](docs/architecture/evidence/item-authoring-v1-dedicated-smoke-report.json)、[控制台命令日志](docs/architecture/evidence/item-authoring-v1-command-console.log)。
- **真实客户端实测（同一最终 JAR，SHA-256 `22c39528…`）**：负责人用现有 MC 26.4.1 客户端登录隔离服，控制台记录 `Sh1noMio` 加入（20:05:34）。负责人回报 `Finished` 后，通过服务端控制台读取该在线玩家 Inventory，确认快捷栏槽位 `9b` 存在由 RIMS 生成的 `rims:pubb/emt_launcher`：原版 `minecraft:paper`、数量 1、显示名 `EMT 发射器`、两行 lore、`max_stack_size=1`，以及 `rims:item` 自定义数据 `schema=1, id=rims:pubb/emt_launcher, attributes={charge:"3", cooldown:"20"}`。这是真实客户端收到 RIMS 创造物品的直接证据；未捕获玩家聊天栏里的 `inspect` 文本，也未实机逐项验证另外两个物品或错误分支。随后 `stop` 正常退码 0，端口无监听。[实机客户端原始日志](docs/architecture/evidence/item-authoring-v1-live-client-console.log)、[实机证据说明](docs/architecture/evidence/item-authoring-v1-live-client-evidence.txt)。
- 上一步 **Runtime Data Contracts v1** 仍保留于 `rims-api/api/runtime`（43 项契约测试继续随全量门禁通过）：[规范](docs/architecture/RUNTIME_DATA_CONTRACTS_V1.md)、[冻结证据](docs/architecture/evidence/runtime-data-v1-evidence.txt)。其 artifact `c555af6d…` 已被本次取代；本版手写物品目录**未接入** `DefinitionRegistry`/`DefinitionBundle`/`LootCatalog`，存储身份也不等于完整 `RuntimeDataVersion`。
- 独立 RFM-013 原型保留在 `spike/rfm-013-version-pinning` @ `380e1fd5`（18 项专项测试，不进生产构建）；RFM-012 实验包保留在 `spike/rfm-012-item-identity` @ `635906cf`，其源码未复制进本生产实现。正式产物内无旧 mcfunction/scoreboard、无 Mixin/access widener；无自动文件监听、游戏实例生命周期、LootService、地图/完整目录派生或 Phase 3 业务。**这些验证不等于剩余 Phase 2 风险已关闭，Phase 3 继续禁止。**
- Phase 1 历史门禁仍有效：RFM-004 限定范围 Loom 多项目/真实 `Identifier` 类型已验证；RFM-006 负向注入曾被拒。GitHub Actions 未推送、未远端执行，其他高级场景未测。

## 文档

- [RIMS Fabric 规范与治理索引（v3.2 审查稿、缺件与状态口径）](docs/governance/README.md)
- [Implementation Specification v3.2（Review Candidate）](docs/governance/RIMS_Fabric_Implementation_Specification_v3.2.md)
- [Migration ADR & Roadmap v3.2（Review Candidate）](docs/governance/RIMS_Fabric_Migration_ADR_Roadmap_v3.2.md)
- [Phase 0–2 Status Matrix v3.2（Review Working Matrix）](docs/governance/RIMS_Fabric_Phase_0-2_Status_Matrix_v3.2.md)
- [ADR-REV-002 深化草案 v2：RFM-010 物理隔离优先（Proposed / Request Changes，待独立复审；未批准）](docs/architecture/ADR_RFM-010_PHYSICAL_ISOLATION.md)
- [RIMS 游戏模块结构（旧数据包增量迁移骨架）](docs/architecture/GAME_MODULE_STRUCTURE.md)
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
main                            = 旧 Datapack（原样保留；不改 origin/main）
fabric/rewrite                  = 新 Fabric 产品历史（30e43c9a 及文档更新；含 Runtime Data Contracts v1 与 Item Authoring v1）
spike/rfm-007-player-recovery   = 独立实验（23d5a8d0，限定范围通过，未合并）
spike/rfm-008-ui-isolation      = 独立实验（7c98331f，限定诊断，未合并）
spike/rfm-009-gamerule-scope    = 独立实验（12d03b97，未合并）
spike/rfm-010-arena-ownership   = 独立实验（af59d2d2，整体 Inconclusive，未合并）
spike/rfm-011-map-rollback      = 独立实验（c91c37dd，仅限定子集通过，整体风险未关闭，未合并）
spike/rfm-012-item-identity     = 独立实验（635906cf，不进生产构建）
spike/rfm-013-version-pinning   = 独立实验（380e1fd5，不进生产构建）
```

上述分支已推送至 `origin` 供远程审查；不修改 `main`、不创建远端 tag、不将实验 Spike 合入生产。`E:\githubREPO\rims_fabric_construct` 既有模板仅参考，未修改。
