# Legacy Datapack 本地冻结记录（RFM-001）

> 冻结日期：2026-12-30  
> 授权：总负责人 Shir0Tak1na 确认“先 pull 最新变更后冻结，作为本地工作依据；不要 push 到远端；新架构跑起来后再对远端打 tag”。  
> 性质：**仅供本地归档与只读参考的历史基线，未推送 tag/分支/归档，旧 Datapack 不是新 Mod 的运行时依赖。**

## 1. 冻结结论与不可变引用

| 项目 | 值 |
|---|---|
| 旧库工作副本 | `D:\down.minecraft\versions\26.3-Fabric 0.20.1\_rims_repo` |
| 远端 | `https://github.com/Shir0Tak1na/RIMS_MCgameserver.git`（只 fetch/pull，绝不 push） |
| 拉取结果 | `git pull --ff-only origin main`：从远端成功 fetch，`Already up to date.`；本地未伪造或改写提交 |
| 冻结分支 | `main`，拉取后仍与 `origin/main` 对齐，工作树干净 |
| 最终提交 | `7f72172b4ccf6f9d7c16f18638948ec51303335283142043152d0d35ce502313` |
| 提交父节点 | `6f6dc70358212221eeaf8d3620910d4d3d76cd58b82ef23cd780adfe85a5dece` |
| 提交者/时间/标题 | Shir0Tak1na；2026-12-30T15:41:19+08:00；`new recipe for tactic items` |
| 本地不可移动 tag | annotated `legacy-datapack-frozen-26.4.1`，tag 对象 `c345f9b57e08b55214bf8f81a6cc1fdee6eabf852558c5293e5e0947f853444c`，peel 到上述提交（该提交树对象为 `926ee5062f42dca3b15fb1d409b4bfd9c633cfbf0631795cef90c87e75bac80b`） |
| Tag 约束 | 不移动、不覆盖、不 force；本次未 `git push`、未创建远端 release/tag、未关闭或修改远端 Issue |

拉取之后才打 tag、再创建 orphan 分支。因此旧提交与所有旧文件仍可从 `main`、tag、bundle、tree ZIP 四处独立恢复。

## 2. 本地只读归档与校验

归档位于旧库工作树之外的相邻目录（不提交进 Fabric orphan 历史）：`D:\down.minecraft\versions\26.3-Fabric 0.20.1\_legacy_freeze_archive_20261230`。

| 文件 | 内容 | 大小（归档时） | SHA-256 |
|---|---|---|---|
| `RIMS_MCgameserver-legacy-7f72172b.bundle` | `git bundle create --all`：完整旧 Git 对象/历史/已有分支 tag 的本地备份 | 8.7 MiB | `ac23d1c7781e3bf14fbf3c82751e8614e91bf66e3df13ab38d851bc9914c68a5` |
| `RIMS_MCgameserver-legacy-7f72172b-tree.zip` | `git archive legacy-datapack-frozen-26.4.1`：tag 指向的完整受控工作树快照 | 7.2 MiB | `fc82e7ed2a0fc614a062a3af7dacf543a9170fa64f8e1d7502911050cdadbfd4` |
| `evidence/mc26.4.1-client-latest.log` | 用户 26.4.1 客户端 2026-12-29 最新日志的本地副本 | 326 KiB | `0a39384688edd1e0f53230a561dac6a3104a364f1b4cd58155aa0faea3294d9f` |
| `evidence/mc26.4.1-client-2026-12-29-4.log.gz` | 用户 26.4.1 客户端历史日志副本 | 8.3 KiB | `85f37f4d5b4f06796c8338cb9e7350ed5a4eca27e5a8362df87e53490e9a4265` |
| `evidence/mc26.3-client-latest.log` | 26.3 客户端日志副本 | 50 KiB | `4fa6e11f6f04aaab73e37241c65e4d95209b6be9b41a56e878dd096493509b7f` |
| `evidence/mc26.3-client-2026-12-29-5.log.gz` | 26.3 客户端归档日志副本；只读原文件，不运行旧包 | 1.1 KiB | `da2a8760c723d6966024769bb658305095d7d95942bdd1be8fca1a4d70423385` |

这些日志副本可能含本地用户名/UUID，仅作本地留档，不放进版本控制、不推送。旧库原有其它备份/工作树/未跟踪缓存没有删除或改写。`git archive` 只含受控 3453 个文件，不含未跟踪缓存；`.git` 目录由 bundle 覆盖。

复现/核对命令：

```bash
git -C _rims_repo rev-parse main
git -C _rims_repo rev-parse 'legacy-datapack-frozen-26.4.1^{commit}'
git -C _rims_repo cat-file -t legacy-datapack-frozen-26.4.1
git -C _rims_repo fsck --full
git clone --bundle _legacy_freeze_archive_20261230/RIMS_MCgameserver-legacy-7f72172b.bundle <新的临时目录>
sha256sum _legacy_freeze_archive_20261230/*.bundle _legacy_freeze_archive_20261230/*.zip
```

旧包运行方式（说明性，本次未重跑旧 Datapack）：从 tag 导出到独立测试目录，把包根 `pack.mcmeta`、`data/` 等放进 `saves/<world>/datapacks/<folder>`，进入对应世界 `/reload`；旧 README 记载出现 `ver0.9.1` 即加载。新工程不复刻此运行时。

## 3. 旧版成果证据盘点（原样归档，不夸大）

### 3.1 Minecraft 26.4.1 适配

- 决策文档（Roadmap/Spec）记载旧 Datapack 已完成 26.4.1 适配并实际运行通过。
- 冻结的 [26.4.1 客户端日志副本]（`evidence/mc26.4.1-client-latest.log`）实测记录 `Loading Minecraft 26.4.1 with Fabric Loader 0.20.1`，并出现 RIMS 服务器消息、`rims:signup/join` 与真实玩家报名交互、PUBB/配置相关运行记录。可见 26.4.1 上确实运行过旧包，不只是计划。
- **证据缺口**：冻结仓库的 `docs/PUBB毒圈重构_实现记录_2026-12-29.md` 同时写明当轮探针是 26.4 vanilla、未连真实玩家客户端、26.4.1 最终验收待升级后补。归档没有完整的版本适配签收表、全量测试清单、每项结果及原始命令输出；`latest.log` 是运行使用证据，不足以独立签收“全部适配验收项”。

### 3.2 PUBB 毒圈重构实时运行

- 冻结的 `docs/PUBB毒圈重构_实现记录_2026-12-29.md` 很详细：记录权威 `zone_state`、中心/边长整数缩放、缩圈阶段数值、`minecraft:out_of_world` 伤害、暴露 tick、Deathmatch、显示 A/B、配置等设计及隔离探针结果（如 `test_engine6`/`probe_render10` 的 `ALL_OK True`，最终域尺寸 203/155/107/59/11/0×0）。
- 同文档明确限制：多数是**服务器端函数/宏执行与数据捕获**，没有真实玩家客户端视觉/多人性能验收；探针环境日志为 MC 26.4。
- **证据缺口**：该记录引用的 `test_engine*.py`、`probe_render*.py`、`server_*.out` 未作为 Git 受控文件出现在冻结树；本次只归档受控源码与说明，没有逐个定位/校验这些未跟踪探针原始日志，所以不把“探针文档记录”升级为“已独立复现的最终 26.4.1 验收”。

### 3.3 Loot 性能“2.03 秒 / 约 −34 秒”原始记录

冻结的 `docs/PUBB战利品表精简重构_实现与验证_2026-12-29.md` 第 6 节同时保存了两套口径：

| 口径 | 原文记录 | 可得结论与限制 |
|---|---|---|
| 26.4 vanilla 隔离服务端 `/reload` | 旧包首次 38.187s；新包首次约 1.09s；随后 5 次 0.903/0.844/0.866/0.875/0.864s，记录称中位数 0.866s、区间 0.844–0.903s；硬件/JVM 同一 `_zone_probe_server`、Java runtime 记为 epsilon、`-Xmx768M`、空玩家 | 服务器探针口径较明确，但缺预热定义、complete raw timestamp log、内存/硬件详情；“首次旧包 38.187s”与“新包首次1.09s”及后续5次应分开，不可混为同一统计 |
| 用户 26.4.1 实际客户端验收 | 5 次加载耗时记录 2.1 / 1.7 / 1.8 / 1.9 / 1.9 秒，文档称均值 **2.03s**；后台同时 2 个 Minecraft 进程负荷均值 2.2s；并称约 −34s | **算术不一致**：列出的 5 个数的平均是 **1.88s**，不是 2.03s；无第 6 个样本或加权说明，缺原始计时起止点、样本数、预热、分位数/标准差、负荷时逐次数据与原始日志。2.2s 只有均值无样本 |

- “约 −34s”不能与上面的 38.187s / 2.03s 直接相减对齐：前者差约 36.16s，与 38.187−2.03 也不同；而且服务器 `/reload` 与客户端加载/用户体感的计时边界不同，不构成可比基线。
- **处置**：归档全部原值，标为历史轶事/待复核记录；不把 2.03s、2.2s 或 −34s 作为新 Fabric Mod 的验收阈值、优化承诺或发布宣传数字。RFM-001 若要正式关闭，应补到原始样本/日志或由负责人书面确认修正口径；RFM-013 以后可重新做可复现实验。

## 4. 静态资源、许可与来源清单

- 来源：全部来自远端 `origin/main` 已提交历史 + 本次只读拉取的客户端日志副本，无外部下载并入旧冻结树。
- 许可：冻结树含 `LICENSE`、`LICENSE-FAQ.md`，正文标明 **RIMS Standard Restriction License 1.0 / RSR-1.0**，SPDX 自定义 `LicenseRef-RSR-1.0`，中文为准；`pack.png`、音效/地图/结构/平衡数据的逐项作者与授权未在本次全面核验。
- 受控规模（`git ls-tree -r legacy-datapack-frozen-26.4.1`）：共 3453 文件。按区域：`data/` 3256、`_legacy/` 70、`docs/` 63、`loot_source/` 50、`tools/` 6、`.github/` 1，其余为根目录 `pack.mcmeta`、`pack.png`、README、许可等。
- 静态资源类别：`pack.mcmeta`+`pack.png`；`data/` 下 13 个命名空间（bridge、colorparty、duel、fbo、minecraft、opencase、pit、probe、pubb、rims、rims_probe、swon、trace），包含函数、成果/战利品表/物品修饰、维度、结构模板 NBT、标签、伤害类型、进度等；`loot_source/` 为生成源；`tools/` 为离线构建/校验脚本；`docs/` 为设计、回归、历史与操作说明。
- 音乐引用了外部 `extrarims:music.*` 事件（冻结 `data` 中有 10 个文件引用），运行日志也有缺少资源包时 unknown soundEvent 的警告；外部音源/资源包许可与分发不包含在本次确认范围。
- ADR-004 复用规则：只复用已确认的规则/平衡数据/地图图像等，每项记录来源、许可、转换方式、新 schema 校验；旧 `.mcfunction`、scoreboard、storage 不得成为新运行时依赖。本次 Fabric 分支未复制任何旧运行时/资源文件，仅新写 RIMS 自有标识代码。

## 5. 旧玩家档案字段盘点（待 RFM-042 决策）

旧版没有独立玩家档案数据库；持久值属于世界 scoreboard/世界存储。冻结文档明确：`pit_gold`（金币）、`pit_xp`（经验）、`pit_level`（等级）、`pit_kills`（累计击杀）、`pit_death_total`（累计死亡）、`pit_best`（历史最高连杀）、`pit_prestige`（转生次数）为跨死亡/跨局保留的 Pit 玩家持久档案。`pit_streak` 是当前连杀（死亡归零），`pit_deaths`/`pit_health`/排名等为本局运行状态，不应误当永久字段。

| 候选永久值（Legacy） | 含义 | 是否决定导入 |
|---|---|---|
| `pit_gold` | 金币余额/购买资源 | 未决定；需负责人确认保留价值后一次性离线工具导入 |
| `pit_xp`, `pit_level` | 经验、等级；转生会清等级/经验并重置 | 未决定；受转生规则影响 |
| `pit_kills`, `pit_death_total`, `pit_best`, `pit_prestige` | 累计击杀、累计死亡、最高连杀、转生次数 | 未决定；保留历史统计的价值需负责人确认 |
| `fbo_wins` | `docs/FBO_Force_Back_Others.md` 记录 FBO 玩家累计胜场；FBO 非 v0.9.1 发布主线 | 记录在案，留待 FBO 规格；本次不导入 |

新 Mod 运行时**不读取**旧 scoreboard/storage。若需要导入，另做一次性离线工具、显式 schema 校验与备份回滚；M0 不实现。

## 6. 14 个 Open Issues 冻结时分类建议

以下于 2026-12-30 以只读 GitHub API 获取 `state=open` 的全部 14 条（均为 issue，不含 PR）；仅本地归档，**未关闭、未改标签、未评论或推送**。分类为基于标题/正文的冻结基线建议，后续在 GitHub 实际操作时由负责人确认。

| Issue | 概要 | 分类 | 理由 / Fabric 承接方向 |
|---|---|---|---|
| #25 | PUBB 负坐标兼容中心镜像偏移 | `Legacy-only` | scoreboard 兼容镜像向零截断的旧实现缺陷，新 Mod 不保留此镜像；负坐标正确性仍应作为未来 Arena/地图验收样例 |
| #24 | 战桥/派对/SWON/FBO 报名、回传、`/reload`、属性还原 | `Migrated requirement` | 可能造成玩家丢队伍/回错维度/属性未还原的产品语义仍有效；对应未来玩家会话/事务/重连/清理契约与回归样本，不移植旧函数 |
| #23 | PUBB 潜影盒被炸、刷物/无限物品等漏洞 | `Legacy-only` | 具体缺陷属于旧命令运行时；防刷/物品身份/容器保护作为未来 RFM-012、RFM-027、PUBB 的反滥用测试主题 |
| #22 | PUBB give 发错物品、跨维泄漏、陷阱残留 | `Legacy-only` | 旧 loot 函数/迁移残留；新物品系统以定义+schema 生成，不继承旧函数名 |
| #21 | 战桥 reload 覆盖 trace、强制开始未清 UI 等 | `Migrated requirement` | “只清理本实例/本游戏拥有的资源”“重载不破坏运行态”仍是新系统硬约束，归 RFM-008/030/032 与生命周期清理 |
| #20 | Pit 商店入口缺失及 actionbar/bounds 瑕疵 | `Legacy-only` | 旧命令入口不存在属于旧实现；可购买的商店体验作为 RFM-036 迁移 Pit 时的产品期望，不自动继承旧 bug |
| #17 | PUBB 战利品菜单/脚本盲区/神器属性遗留 | `Legacy-only` | 旧权重菜单与旧生成链问题；未来 Loot 新 schema 与属性校验独立覆盖，不复用旧 DRAFT 校验器盲区 |
| #14 | 传说权重显示 -90% | `Superseded` | 根因是旧 scoreboard 假玩家未初始化；新运行时弃用该 UI/计分板状态，数值显示正确性由新的呈现/配置测试保障 |
| #13 | 各玩法 cfg 聊天栏迁移箱子 GUI | `Migrated requirement` | 提升配置可访问性/易用性的需求继续有效，归未来管理配置/UI；具体箱子 GUI 形态需按 ADR 和实现再定，本阶段不实施 |
| #12 | ColorParty HUD 使用 `@a` 泄露场外 | `Still relevant to Fabric` | 直接支持玩家级 UI 所有权和实例隔离；必须由 RFM-008/030 实测按实例/玩家定向展示与恢复 |
| #11 | 近战伤害归因缺维度隔离 | `Still relevant to Fabric` | 跨玩法误记的隔离风险仍需验证；未来 DamageTrace 必须基于实例/玩家归属，RFM-025 覆盖，RFM-014 线程/映射处理另测 |
| #9 | 非当前玩法 stop 可释放他人计划槽 | `Still relevant to Fabric` | 资源所有权/只释放自身租约的核心教训；归实例生命周期、UI/计划槽所有权与清理测试 |
| #8 | 维度作用域检查器误判任意实体 tag | `Legacy-only` | 旧 Python 检查器不进入新构建；其教训（全局 tag/选择器不等同维度隔离）保留为 Fabric 动态隔离测试的反例 |
| #2 | SWON 战利品兼容性与 Gamerule 恢复 | `Migrated requirement` | 规则恢复保留为 RFM-009/032 的 GameRuleLease；“游戏直接依赖另一游戏掉落表”不得照搬，SWON 掉落期望与跨游戏边界要在 RFM-035 前重新验证 |

未使用 `Closed by frozen baseline`：冻结时这 14 条均在远端保持 Open，冻结并不等于修复或批量关闭。

## 7. RFM-001 完成度与后续

- **已完成**：拉取最新旧 `main`；确认干净冻结 SHA；创建本地 annotated immovable-by-policy tag；完整 Git bundle + 受控树归档 + 校验和；选定运行日志副本；许可/资源盘点；Pit/FBO 档案字段初盘；14 条 open issues 逐项分类建议；旧运行时与新 orphan 历史隔离。
- **未完成/需负责人后续决定**：正式发布只读归档/Release 与远端 tag 顺延到新架构实跑验收后；2.03s 测量记录口径需澄清；旧 26.4.1 全量签收与探针原始日志需补齐；档案导入范围与 RFM-042 未决定；旧资源逐项许可未全面审计。
- 因而本文标题是“本地冻结记录”：源码基线已冻结完成；RFM-001 作为需对外发布完整证据包的 Issue 尚不标为全部关闭。没有 push、没有远端 tag。
