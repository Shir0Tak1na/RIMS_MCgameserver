# R.I.M.S. · 域栊集成处理程式

> Minecraft **26.3** 的小游戏服务端数据包组。三个小游戏各占一个**自定义维度**，互不干扰，也不再动主世界。

![version](https://img.shields.io/badge/version-0.8.0-6efff5) ![mc](https://img.shields.io/badge/Minecraft-26.3-95ffe9) ![license](https://img.shields.io/badge/license-RSR--1.0-ffd36e)

## 三个玩法

| 玩法 | 开始 | 中止 | 场地维度 | 一句话 |
|---|---|---|---|---|
| **PUBB 大逃杀** | `/function pubb:start` | `/function pubb:stop` | `pubb:arena` | 240×240 网格由 31 个地形模板现场生成，跳伞空投、逐阶段缩圈、空投补给、终局死斗 |
| **战桥** | `/function bridge:start` | `/function bridge:stop` | `bridge:arena` | 5 段结构模板拼出 113 格战场，红蓝分队、3 秒倒计时、冲进对方洞口得分；伤害追溯同 `trace:` |
| **色盲派对** | `/function colorparty:start` | `/function colorparty:stop` | `colorparty:arena` | 60×60 色块棋盘，踩错颜色塌陷，逐轮淘汰到最后一人 |

三个玩法都跑过完整一局验收（见 [接受记录](docs/维度设计_2026-12-14.md)）。

### 出入口契约

```
主世界 -361 92 -307 等待
        │  报名的人被拉进对应维度（没报名的原地不动）
        ▼
  pubb:arena / bridge:arena / colorparty:arena
        │  一局结束
        ▼
rims:dim/evacuate 送回主世界（位置 + 个人重生点一起复位）
```

## 安装

1. 把本库根文件夹`rims`放进存档文件夹的数据包目录下。即 `[版本文件夹]/saves/<worldname>/datapacks/<任意位置>`；
2. 启动游戏，进入对应存档`/reload`；
3. 聊天栏出现 `ver0.8.0` 即加载成功。

### 版本与快照

- **已发布版本号只在整轮测试通过后才升**；当前已发布 **0.8.0**（2026-12-15，伤害追溯）。
- 迭代期间不升号，用 `snapshot YYYY/MM/DD HH:MM:SS` 区分：`/reload` 后聊天栏最后一行就是这个时间戳，和 [变更记录](docs/CHANGELOG.md) 里「未发布」小节对得上，就是同一版。
- 攒够一轮、清单全过之后再定版号，并把「未发布」那节收进正式版本。

首次进入会创建三个维度（`pubb:arena` / `bridge:arena` / `colorparty:arena`），地形统一为「基岩 −64 + 128 层水 = 水面 y64」。

## 命令速查

| 命令 | 作用 |
|---|---|
| `/function rims:load` | `/reload` 后入口（由 `minecraft:tags/function/load.json` 调用） |
| `/function rims:dim/where` | 告诉你现在在哪个维度 |
| `/function pubb:start` / `pubb:game/run` | 大厅开局（60 秒倒计时）/ 跳过大厅直接开 |
| `/function pubb:cfg` | PUBB 配置菜单（阶段时长、圈速、物资数量……） |
| `/function pubb:diag` | 建图/失败诊断 |
| `/function bridge:status` | 战桥比分与就绪状态 |
| `/function bridge:debug/build` | 按模板重建战桥场地 |
| `/function colorparty:debug/build` | 重建派对棋盘 |
| `/function rims:dim/back` | 把自己送回主世界等待区 |

### 探针（排障用，只读）

| 命令 | 看什么 |
|---|---|
| `/function probe:help` | 可点击的探针索引 |
| `/function probe:all` | 环境 + 三个玩法 + 异常自检一次跑完 |
| `/function probe:env` | 三个维度是否在位、边界、你在哪个维度 |
| `/function probe:pubb` | 状态机、建图计数、阶段计时、空投、物资、圈心 |
| `/function probe:bridge` | 状态、就绪标记、比分、场地与备份完整性 |
| `/function probe:colorparty` | 状态、轮次、存活、棋盘完整性 |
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

## 目录结构

```
data/
  pubb/          大逃杀本体（660 个函数）
    function/    game drop zone loot mapgen final bomb item tint infinite give tracker
                 mushroom ingot_sword artifact food wanted death damage trace killfeed stats
                 hud reset cfg help player dim
    structure/   31 个 48×48 地形模块（pubb:<name>）
    loot_table/  163 张 · advancement/ 77 个 · tags/
  bridge/        战桥（80 个函数 + 5 段结构模板）
  colorparty/    色盲派对（54 个函数 + 16 个方块标签）
  rims/          框架层：load / tick 分发、util 工具、被存档引用的冻结 id
  probe/         只读探针：排障用，不出货、不改状态（8 个函数）
  opencase/      兼容别名：整份镜像 pubb 的 163 张战利品表，让旧结构里的箱子还能出货
  minecraft/     只放必须占原版命名空间的东西：tags/function/{load,tick}.json
docs/            设计、审计、回归、变更记录
_legacy/         已退役的资源归档（不进游戏包）
pack.mcmeta       数据包元信息
```

## 兼容性

| 版本 | 状态 | 说明 |
|---|---|---|
| **26.3** | ✅ 实测 | 本仓库唯一验证过的版本；三局整局通过 |
| 26.0 ~ 26.2 | ⚠ 未验证 | `dimension_type` 的 `attributes` / `default_clock` / `timelines` 与 `world_clock` 注册表是 26.3 的写法，旧版本不认这些字段会导致整包加载失败 |
| 26.4 | ⚠ 未验证 | 字段若被重命名同样会失败；命令层（`place template`、`execute if dimension`、`function ... with storage`）本身是 1.20+ 的通用写法 |

`pack.mcmeta` 按 26.3 的 data format 121.0 声明：`min_format: [121, 0]` / `max_format: [121, 0]`（不再保留旧版 `pack_format` 兼容字段）。

## 文档

| 文档 | 内容 |
|---|---|
| [名称空间结构](docs/名称空间结构.md) | 四个命名空间各管什么、命名规则、哪些 id 冻结不能改 |
| [维度设计](docs/维度设计_2026-12-14.md) | 三个维度的地形/边界/入场时机、战桥五段基线、验收记录 |
| [游戏流程与状态机](docs/游戏流程与状态机.md) | 一局的完整链路、状态表、守卫 |
| [伤害追溯](docs/伤害追溯.md) | 掉血结算：双方加成拆解、双向伤害、推演公式与已知边界 |
| [回归测试清单](docs/回归测试清单.md) | 开服前／改包后按表验证 |
| [变更记录](docs/CHANGELOG.md) | 按版本记录改动 |
| [文档索引](docs/README.md) | 全部文档入口 |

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
