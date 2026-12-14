# R.I.M.S. · 域栊集成处理程式

> Minecraft **26.3** 的小游戏服务端数据包组。三个小游戏各占一个**自定义维度**，互不干扰，也不再动主世界。

![version](https://img.shields.io/badge/version-0.7.12-6efff5) ![mc](https://img.shields.io/badge/Minecraft-26.3-95ffe9)

## 三个玩法

| 玩法 | 开始 | 中止 | 场地维度 | 一句话 |
|---|---|---|---|---|
| **PUBB 大逃杀** | `/function pubb:start` | `/function pubb:stop` | `pubb:arena` | 240×240 网格由 31 个地形模板现场生成，跳伞空投、逐阶段缩圈、空投补给、终局死斗 |
| **战桥** | `/function bridge:start` | `/function bridge:stop` | `bridge:arena` | 5 段结构模板拼出 113 格战场，红蓝分队、3 秒倒计时、冲进对方洞口得分 |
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

1. 把仓库内容放进 `world/datapacks/<任意名字>/`；
2. `/reload`；
3. 聊天栏出现 `ver0.7.12` 即加载成功。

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

## 目录结构

```
data/
  pubb/          大逃杀本体（639 个函数）
    function/    game drop zone loot mapgen final bomb item tint infinite give tracker
                 mushroom ingot_sword artifact food wanted death damage killfeed stats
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
| [回归测试清单](docs/回归测试清单.md) | 开服前／改包后按表验证 |
| [变更记录](docs/CHANGELOG.md) | 按版本记录改动 |
| [文档索引](docs/README.md) | 全部文档入口 |

## 作者

**白崎凌泷 | Shir0Tak1na** 和 **DeepSeek Harness**

## 许可

作者保留所有权利。想在别的项目里复用其中某一部分，先开个 issue 聊一下。
