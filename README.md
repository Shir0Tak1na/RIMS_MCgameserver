# R.I.M.S. · 域栊集成处理程式

> Minecraft **26.3** 的小游戏服务端数据包组。四个主线玩法与 FBO 各占一个**自定义维度**，互不干扰，也不再动主世界。

![version](https://img.shields.io/badge/version-0.9.1-6efff5) ![mc](https://img.shields.io/badge/Minecraft-26.3-95ffe9) ![license](https://img.shields.io/badge/license-RSR--1.0-ffd36e)

## 主线玩法

| 玩法 | 开始 | 中止 | 场地维度 | 一句话 |
|---|---|---|---|---|
| **PUBB 大逃杀** | `/function pubb:start` | `/function pubb:stop` | `pubb:arena` | 240×240 网格由 31 个地形模板现场生成，跳伞空投、逐阶段缩圈、空投补给、终局死斗 |
| **战桥** | `/function bridge:start` | `/function bridge:stop` | `bridge:arena` | 5 段结构模板拼出 113 格战场，红蓝分队、60 秒大厅等待（`lobby_time` 可调）、冲进对方洞口得分；伤害追溯同 `trace:` |
| **色盲派对** | `/function colorparty:start` | `/function colorparty:stop` | `colorparty:arena` | 60×60 色块棋盘，踩错颜色塌陷，逐轮淘汰到最后一人 |
| **天弃之子** | `/function swon:lobby` | `/function swon:stop` | `swon:arena` | 报名大厅倒计时、跳伞入场、40 种灾害轮转、终局 DEATHMATCH；伤害追溯同 `trace:` |

四个玩法都跑过完整一局验收（见 [接受记录](docs/维度设计_2026-12-14.md) 与 [变更记录](docs/CHANGELOG.md) 0.9.0）。

### FBO · Force Back Others（`feature/fbo` 开发分支）

新增的 8 人击退小游戏，使用独立的 `fbo` 命名空间与 `fbo:arena` 维度：`to_death` 最后存活者获胜，`to_top` 限时击落得分，`random` 发车时随机二选一。聊天栏可点击报名；管理员用 `/function fbo:start` 选择模式并经通用开场计划开启 60 秒报名，也可用 `/function fbo:status`、`/function fbo:stop` 查看或中止。地图支持固定模板注册与 `mapgen` 加权随机模块，详见 [FBO 使用说明](docs/FBO_使用说明.md)、[地图接口](docs/FBO_地图接口.md) 和 [FBO_mapgen](docs/FBO_mapgen.md)。该玩法尚未并入 `v0.9.1` 发布版。

### Duel · 1v1 单挑

Duel 已并入 `main`，使用 `duel` 命名空间与独立维度 `duel:arena`。管理员执行 `/function duel:start` 打开 Kit 选择面板，也可直接使用 `/function duel:start/classic`、`/function duel:start/sumo`、`/function duel:start/builduhc`、`/function duel:start/archer` 或 `/function duel:start/crossbow` 开启对应 Kit 的 60 秒报名；成功开启新计划时，选 Kit 的管理员会自动报入**正常单挑位**。执行 `/function duel:stop` 可取消报名或中止对局。

- 报名已接入 `rims:signup` 统一名单（玩法编号 7）。玩家执行 `/function duel:join` 或点击统一播报的报名按钮后**先选模式，点击即自动报名**：`[正常单挑]` 占正常单挑位（`role=1`，最多 2 人，满 2 人提前开打，倒计时结束不足 2 人只取消本次发车并保留名单）；`[观战位]` 是辅助报名位（`role=2`，不计入单挑位人数、不设上限），入场时切**旁观模式**并与选手一同传送到 `duel:arena` 观战点。`/function duel:leave` 或 `/function rims:signup/leave` 可退出；旧 `duel:lobby/join|leave` 与报名阶段的 `/trigger duel_join set 1|2` 保留兼容。对局进行中不接受新报名。
- 入场后有 3 秒冻结倒计时，采用 BO1 赛制，支持击杀、掉落虚空、断线与超时结算。结束时全服播报胜者剩余血量、双方造成伤害及回复血量，伤害统计复用 `trace:`。
- 已报名观战位入场后可用入场提示的 `[退出观战]`（`/trigger duel_spec set 2`）或 `/function duel:leave` 退出回主世界；对局开始公告仍附带临时的 `[点击观战]` 按钮（`/trigger duel_spec set 1`，仅主世界可点），供未预报名观战位的玩家临时加入观战。对局结束后选手和观战者统一返回主世界。

| 模式 | 装备与规则 | 地图池 |
|---|---|---|
| **Classic** | 铁套、铁剑、斧、盾牌与牛排 | 竞技场池 |
| **Sumo** | 空手互推，击落虚空获胜 | Sumo 专用池 |
| **BuildUHC** | 钻套、剑弓、工具、方块、水岩浆与金苹果，禁自然回血 | 竞技场池 |
| **Archer** | 铁套、力量 I / 无限弓与牛排 | 竞技场池 |
| **Crossbow** | PUBB 诸葛连弩、红蓝皮套、石剑、工具、箭矢、筑墙砖、珍珠与金苹果；1 / 3 / 5 / 7 分钟升级石剑并补给，10 分钟强制平局 | 竞技场池 |

竞技场池包含基础竞技场与 `river1`，Sumo 专用池包含八角悬浮台与 `cake`，池内随机轮换并避免连续重复。`/scoreboard players set map duel_cfg 0` 使用自动轮换，正数可指定当前模式地图池内的地图编号（1 基础竞技场、2 八角悬浮台、3 `river1`、4 `cake`）。Kit 与地图分别通过 `#duel:kit/*`、`#duel:map/*` 函数标签扩展，开场接入 `rims:plan`（玩法编号 7），报名已改用 `rims:signup` 统一名单与 `rims_signup_role` 类型（正常单挑位/观战位），旧的 `duel_join` 触发器与 `duel_pending` 仅保留兼容/迁移清理。

### 开场计划管理器（六个报名玩法共用）

PUBB、战桥、色盲派对、天弃之子、FBO 与 Duel 的开场走同一条流水线 `rims:plan`：**受理 → 备场 → 倒计时 → 入场**。天坑是随时可进的独立小游戏，不经过开场计划，也不占用计划槽。

**报名流程（2026-12-28 Duel 接入统一报名）**：全部报名玩法统一为同一套聊天栏报名：管理员 `<玩法>:start`（天弃之子为 `swon:lobby`）开启报名 → 玩家 `<玩法>:join` / `<玩法>:leave` 加入或退出 → 倒计时结束按各玩法 `min_players..max_players` 校验，达标才发车，只把报名者转入对局；人数不足或中途取消时**报名名单保留**。PUBB、战桥、色盲派对、天弃之子、FBO 与 Duel 共用 `data/rims/function/signup/` 的 `rims_signup_pending` / `rims_signup_game`（1..5、7）+ `rims_signup_role`（1 主报名位/2 辅助观战位，目前仅 Duel 使用）与 `rims_plan`，不再各记一份候场名单。**Duel 先选模式再自动报名**：正常单挑位是主报名位（最多 2 人），观战位是辅助报名位（不计入主位人数与发车门槛），入场时旁观模式随选手一同传送到 `duel:arena`。**天坑不在内**：它是随时可进入的独立小游戏，`pit:start`/`pit:join` 空闲时立即开局并入场，对局中仍可从主世界中途加入并恢复计时/侧栏；不设报名时间、人数门槛与开场倒计时，也不占用 `rims_plan`。`pubb:game/run`、`bridge:start/test`、`colorparty:start/test` 等调试/旧直开入口保留；战桥与色盲派对只收生存/冒险报名。细节见 [报名流程](docs/报名流程.md)。 六个报名玩法大厅倒计时统一使用顶部 `rims:lobby` BossBar 与 cue 0 随机大厅曲（`rims:plan` 统一启动/停止）；报名不限维度，天坑对局中也可报名其他玩法，真正发车入场前会自动退出天坑再传送（`rims:transfer/leave_pit`）。

- 互斥从 12 条散落的 `if score … run return 0` 收成一张表（`rims:plan/taken`）；
- 「等建图」「倒计时」「超时强推 / 建图失败不强推」只在一个地方实现；
- 玩法只在 `<玩法>:plan/*` 写自己的钩子（人数、分队、清包、播报、入场），入口写 `req_*` 再调 `rims:plan/open`。

细节与「加新玩法」的步骤见 [开场计划管理器](docs/开场计划管理器.md)。

大厅、开场、缩圈、终局、死斗的音乐由 `rims:music` 统一播放（资源包里的 `extrarims:music.*` 事件），下一阶段会盖掉上一首，阶段结束也会停，见 [音乐播放](docs/音乐播放.md)。

### 出入口契约

```
主世界 -361 92 -307 等待
        │  报名的人被拉进对应维度（没报名的原地不动）
        ▼
  pubb:arena / bridge:arena / colorparty:arena / swon:arena / fbo:arena / duel:arena
        │  一局结束
        ▼
rims:dim/evacuate 送回主世界（位置 + 个人重生点一起复位）
```

## 安装

1. 把本库根文件夹`rims`放进存档文件夹的数据包目录下。即 `[版本文件夹]/saves/<worldname>/datapacks/<任意位置>`；
2. 启动游戏，进入对应存档`/reload`；
3. 聊天栏出现 `ver0.9.1` 即加载成功。

### 版本与批次

- **当前版本是 0.9.1**（2026-12-23 定版；2026-12-24 用户确认当时全部测试通过，并补修外部 issue 的吸收伤害追溯）。`/reload` 后聊天栏显示 `ver0.9.1`；本版把 0.9.0 之后 2026-12-18、12-19、12-23 各批改动一并归档，详见 [变更记录](docs/CHANGELOG.md)。
- 版本号是发布批次标记，由维护者结合整体验收决定；通过证据分为用户实机汇总、静态检查和隔离服务端冒烟，不能互相替代。
- 2026-12-24 晚 main 快进并入 Vellow 的 5 个上游修复，**版本串仍为 0.9.1、原 v0.9.1 tag 不移动**；这不代表上游 12-24 的后续修复已升版，详见 [变更记录](docs/CHANGELOG.md)。定版后的改动保存在 git 历史，是否再定版由维护者决定。
- 当前 main 已包含未升版的 PUBB 战利品表重构，并已同步 live 数据包：内容与权重改由 `loot_source/pubb` 生成，新增独立的弹药类别、逐池逐抽升档、数量恢复、双行配色提示、逐件异色与空投赠礼；验证范围与容量边界见 [战利品表重构实现与验收](docs/PUBB战利品表重构_实现与验收.md)。

首次进入会创建四个维度（`pubb:arena` / `bridge:arena` / `colorparty:arena` / `swon:arena`），地形统一为「基岩 −64 + 128 层水 = 水面 y64」。

## 命令速查

| 命令 | 作用 |
|---|---|
| `/function rims:load` | `/reload` 后入口（由 `minecraft:tags/function/load.json` 调用） |
| `/function rims:dim/where` | 告诉你现在在哪个维度 |
| `/function pubb:start` | 开启 PUBB 报名（默认 60 秒，报名与建图并行；人数达标自动发车） |
| `/function pubb:join` / `pubb:leave` | 玩家加入 / 退出 PUBB 报名候场（可提前预报名） |
| `/function pubb:game/run` | 训练/调试直开：跳过报名与倒计时，建好即入场 |
| `/function pubb:cfg` | PUBB 配置菜单（阶段时长、圈速、物资数量……） |
| `/function pubb:diag` | 建图/失败诊断 |
| `/function bridge:start` / `/function bridge:join` / `/function bridge:leave` | 战桥开启报名 / 玩家报名、退出候场（预选队仍用 `bridge:join/red`、`blue`、`leave`） |
| `/function colorparty:start` / `/function colorparty:join` / `/function colorparty:leave` | 色盲派对开启报名 / 玩家报名、退出候场 |
| `/function bridge:status` | 战桥比分与就绪状态 |
| `/function pit:start` / `/function pit:join` / `/function pit:leave` | 天坑：立即开局 / 进入天坑（空闲直接开局并入场；对局中可从主世界中途加入并恢复计时/侧栏；不设报名）/ 离开对局 |
| `/function pit:map/list` | 天坑：列出所有已注册地图的编号、模板、名称与当前配置编号 |
| `/function bridge:debug/build` | 按模板重建战桥场地 |
| `/function colorparty:debug/build` | 重建派对棋盘 |
| `/function rims:dim/back` | 把自己送回主世界等待区 |
| `/function rims:plan/status` | 开场计划：阶段、倒计时、备场等待、上次结果 |
| `/function rims:music/status` | 音乐：当前 cue、是否在放、曲目 id；`/function rims:music/stop` 手动停 |

### 探针（排障用，只读）

| 命令 | 看什么 |
|---|---|
| `/function probe:help` | 可点击的探针索引 |
| `/function probe:all` | 环境 + 现有玩法探针（PUBB、战桥、派对、天弃之子；暂不含 FBO）+ 开场计划 + 音乐 + 异常自检一次跑完 |
| `/function probe:env` | 四个维度是否在位、边界、你在哪个维度 |
| `/function probe:pubb` | 状态机、建图计数、阶段计时、空投、物资、圈心 |
| `/function probe:bridge` | 状态、就绪标记、比分、场地与备份完整性 |
| `/function probe:colorparty` | 状态、轮次、存活、棋盘完整性 |
| `/function probe:plan` | 开场计划槽位、阶段、倒计时、备场等待 |
| `/function probe:anomaly` | 只报不符合预期的项 |

### 伤害追溯（PUBB）

每次掉血都能看到**双方各自的加成**、**各自打了多少**、**为什么是这个数**。

| 入口 | 看什么 |
|---|---|
| 每击 actionbar | 只报一个百分比：`命中 6.4 · 87.5%`（绿=加强 / 红=减弱 / 灰=正好）、`受到 6.4 近战 · 87.5%`；没有攻击者的伤害按类别显示：`受到 4.0 弹射物（箭）`、`受到 6.4 摔落（摔落）`，有抗性折算时再带 `· 40.0%` |
| 淘汰公示 | 武器、致死一击（本应 / 百分比）、攻击侧与防御侧的**全称明细**（为零不写，含主手附魔名）、推演与差额、交锋两行写成「A 对 B / B 对 A」 |
| 结算排行榜 | 对局结束给总输出 / 总承伤前三（承伤含非玩家伤害） |
| `/trigger rims_trace set 1` | 我现在的攻/防加成明细 + 本局数据 + 交锋 |
| `/trigger rims_trace set 2` | 最近一次伤害的完整追溯 |
| `/function pubb:trace/probe` | 只读自检（含“手持武器却读不到修饰符”这类静默失败） |

设计、公式与已知边界见 [伤害追溯](docs/伤害追溯.md)。

### PUBB 物品获取

| 入口 | 内容 |
|---|---|
| `/function pubb:give/list` | 原物品获取菜单；末行新增异色食物与扩展物品入口 |
| `/function pubb:give/food_list` | 63 种异色食物的直接获取菜单（21 种基础食物 × 迅食／丰食／奇食），每种每次 1 件 |
| `/function pubb:give/ext_menu` | 7 种火箭筒、4 种陷阱、6 件背包干扰工具，各有独立获取 function |

设计口径见 [PUBB 扩展物品设计案](docs/PUBB扩展物品_设计案.md)，最终落盘值和限制见 [实现与验收记录](docs/PUBB扩展物品_实现与验收.md)。
PUBB 地面箱子／空投的战利品内容、权重、稀有度提示及兼容入口见 [PUBB 战利品表重构：实现与验收](docs/PUBB战利品表重构_实现与验收.md)。

## 目录结构

```
data/
  pubb/          大逃杀本体（1009 个函数；含 2026-12-24 并入的上游修复与后续重构）
    function/    game drop zone loot mapgen final bomb item tint infinite give tracker
                 mushroom ingot_sword artifact food wanted death damage trace killfeed stats
                 hud reset cfg help player dim plan ext projectile trap interference inventory
                 border lobby rank
    structure/   31 个地形结构（pubb:<name>）
    loot_table/  458 张（其中生成器自有 286 张；另有物品本体表） · advancement/ 81 个 · tags/ 56 个
  bridge/        战桥（91 个函数 + 5 段结构模板）
  colorparty/    色盲派对（56 个函数 + 32 个方块标签）
  swon/          天弃之子（554 个函数、7 个进度、6 个 predicate）
  trace/         通用伤害追溯（39 个函数）
  rims/          框架层：load / tick 分发、util 工具、plan 开场计划管理器、music 音乐播放、冻结 id
  probe/         只读探针：排障用，不出货、不改状态（11 个函数）
  opencase/      3 张旧顶级 id 的转发入口；原 163 张旧快照已退役（见名称空间结构）
  minecraft/     只放必须占原版命名空间的东西：tags/function/{load,tick}.json
docs/            设计、审计、回归、变更记录
loot_source/pubb/ PUBB 战利品源数据（tiers、offers、异色、赠礼）；改源后用 tools/build_loot.py 生成
_legacy/         已退役的资源归档（不进游戏包）
pack.mcmeta       数据包元信息
```

## 兼容性

| 版本 | 状态 | 说明 |
|---|---|---|
| **26.3** | ✅ 实测 | 本仓库唯一验证过的版本；四局整局通过 |
| 26.0 ~ 26.2 | ⚠ 未验证 | `dimension_type` 的 `attributes` / `default_clock` / `timelines` 与 `world_clock` 注册表是 26.3 的写法，旧版本不认这些字段会导致整包加载失败 |
| 26.4 | ⚠ 未验证 | 字段若被重命名同样会失败；命令层（`place template`、`execute if dimension`、`function ... with storage`）本身是 1.20+ 的通用写法 |

`pack.mcmeta` 按 26.3 的 data format 121.0 声明：`min_format: [121, 0]` / `max_format: [121, 0]`（不再保留旧版 `pack_format` 兼容字段）。

## 文档

| 文档 | 内容 |
|---|---|
| [名称空间结构](docs/名称空间结构.md) | 各命名空间各管什么、命名规则、哪些 id 冻结不能改 |
| [维度设计](docs/维度设计_2026-12-14.md) | 各维度的地形/边界/入场时机、战桥五段基线、验收记录 |
| [开场计划管理器](docs/开场计划管理器.md) | 五个玩法共用的开场流水线：钩子、分数、互斥、加新玩法 |
| [音乐播放](docs/音乐播放.md) | 大厅 / 开场 / 缩圈 / 终局 / 死斗的音乐 cue 与停止策略 |
| [FBO 使用说明](docs/FBO_使用说明.md) | Force Back Others：装备、两种模式、报名发车、管理员调试与实机验收清单 |
| [FBO 地图接口](docs/FBO_地图接口.md) | 新增固定地图的钩子、模板、注册与验收 |
| [FBO_mapgen](docs/FBO_mapgen.md) | 随机地图模块注册、权重抽取与扩展方式 |
| [FBO 实现说明](docs/FBO_Force_Back_Others.md) | FBO 内部函数索引、状态与开发记录 |
| [天坑模式](docs/天坑模式.md) | 天坑 The Pit：规则、命令、配置、一键退出、击杀金苹果、无自然刷怪与取消边界、地图接口摘要与验收步骤 |
| [天坑初始装备说明](docs/天坑初始装备说明.md) | 9 项起始物品（8 件不可破坏物品 + 32 支箭）、盾牌直接进副手、迅捷 II、附魔与验收 |
| [天坑地图接口](docs/天坑地图接口.md) | 单维度地图模板、管理区清场/建场、无刷怪群系覆盖、原版最大边界、钩子契约、注册新图、换图与排查 |
| [游戏流程与状态机](docs/游戏流程与状态机.md) | 一局的完整链路、状态表、守卫 |
| [伤害追溯](docs/伤害追溯.md) | 掉血结算：双方加成拆解、双向伤害、推演公式与已知边界 |
| [回归测试清单](docs/回归测试清单.md) | 开服前／改包后按表验证 |
| [变更记录](docs/CHANGELOG.md) | 按版本记录改动 |
| [外部 issue 复核](docs/外部issue复核_2026-12-24.md) | v0.8.0 两项 issue 的真伪、补修与验证边界 |
| [PUBB 战利品表重构](docs/PUBB战利品表重构_实现与验收.md) | 源数据与生成器、逐池逐抽升档、双行提示与数量、十类别、异色与空投赠礼、兼容入口及容量警告 |
| [文档索引](docs/README.md) | 全部文档入口 |
| [tools/check_pack.py](tools/check_pack.py) | 改完跑一次：函数引用 / 宏规则 / JSON / 钩子表（`python tools/check_pack.py .`） |

## 作者

**白崎凌泷 | Shir0Tak1na** 和 **DeepSeek Harness**

## 许可

**RIMS Standard Restriction License 1.0（RSR-1.0）** —— 全文见 [LICENSE](LICENSE)（中文为准，附英文对照）；常见问题与申请模板见 [LICENSE-FAQ.md](LICENSE-FAQ.md)。

| | |
|---|---|
| ✅ 不用问 | 自建 / 自管服务器与存档里使用；复制、修改自用；视频、直播、文章里展示并注明出处 |
| ⚠️ 要先问 | 再分发、转载、镜像；整包或改版独立上传；整合包里**附带文件** |
| ❌ 不可以 | 署名为自己的作品；做成与本软件竞争的商业产品或服务；移除版权与许可 |

`RIMS` = **RyuAero Integrated Manage System**。自定义许可，SPDX 记为 `LicenseRef-RSR-1.0`，GitHub 等平台会显示为 “Other”，属正常现象。

想整包搬走或合作：开 issue 或邮件 `3090454831@qq.com`，说明用途、分发范围、是否收费、是否修改。
