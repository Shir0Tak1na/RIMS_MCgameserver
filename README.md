# R.I.M.S. · Paper Server Edition (`plugins` 分支)

> **R.I.M.S.（域栊集成处理程式）Paper 服务端插件版**  
> 将原 `RIMS_MCgameserver` 复合数据包完整重构并拆分为 **11 个松耦合、可独立装卸的 Paper 26.4.1 插件**（Java 25 + Gradle 9.9.4），原生接入 Multiverse-Core、PlaceholderAPI、TAB、LuckPerms、Vault、WorldEdit、FancyNpcs 等主流生态插件。

![version](https://img.shields.io/badge/version-0.9.1--SNAPSHOT-6efff5) ![paper](https://img.shields.io/badge/Paper-26.4.1-00c8ff) ![java](https://img.shields.io/badge/Java-25_LTS-orange) ![plugins](https://img.shields.io/badge/Plugins-11_Modules-brightgreen) ![license](https://img.shields.io/badge/license-RSR--1.0-ffd36e)

> [!NOTE]
> 本分支（`plugins`）为 **Paper 插件化开发分支**；原版纯数据包版本仍保留在 [`main`](https://github.com/Shir0Tak1na/RIMS_MCgameserver/tree/main) 分支，互不干扰。

---

## 🏗️ 架构总览（11 个独立插件）

```mermaid
flowchart LR
    MV["Multiverse-Core 5.9+"] --> CORE["rims-core<br/>核心框架 (并行房间 / 报名 / 多世界 / 音乐 / PAPI / 探针)"]
    CORE --> TRACE["rims-trace<br/>通用伤害追溯"]
    CORE --> LOOT["rims-loot<br/>28 神器武器库 & 战利品池"]
    CORE --> GUI["rims-gui<br/>综合控制面板 & 个人 Kit 布局"]
    CORE --> CP["rims-colorparty<br/>色盲派对"]
    CORE --> PIT["rims-pit<br/>天坑"]
    CORE --> BR["rims-bridge<br/>战桥"]
    CORE --> DUEL["rims-duel<br/>1v1 单挑"]
    CORE --> FBO["rims-fbo<br/>Force Back Others"]
    CORE --> SWON["rims-swon<br/>天弃之子"]
    CORE --> PUBB["rims-pubb<br/>PUBB 大逃杀"]
    LOOT -.诸葛连弩 / 筑墙砖 / 神器池.-> DUEL
    LOOT -.空投神器 & 遗物池.-> PUBB
    TRACE -.伤害统计 / 击杀归因.-> BR
    TRACE -.伤害统计 / 击杀归因.-> DUEL
    TRACE -.伤害统计 / 击杀归因.-> SWON
    TRACE -.伤害统计 / 击杀归因.-> PUBB
```

### 插件清单

| 插件 Jar | 角色 | 前置依赖 | 核心能力 |
|---|---|---|---|
| **`rims-core`** | 核心前置 | `Multiverse-Core` 5.9+ | 并行多房间 `PlanManager`、统一报名（人数不足自动释放名单）、房间级准备音乐、多世界管理（自动禁刷怪/禁昼夜天气）、`/lobby` `/hub`、个人快捷栏布局存储、`ReloadRegistry`、PlaceholderAPI `%rims_*%`、只读探针 |
| **`rims-trace`** | 独立模块 | 无（可选被各玩法接入） | 伤害事件追溯、ActionBar 实时占比、击杀公示、局末伤害排行榜 |
| **`rims-loot`** | 独立武器库 | `rims-core` | 原数据包 28 件特色神器/武器（诸葛连弩 32 连发、筑墙砖、SSG 8000、撬棍、影步、一瞬、触及、天降正义、C4、回见、救援平台、放大/缩小蘑菇等）、自定义物品录入 `/rloot register`、命名战利品池与动态未开箱潜影盒 |
| **`rims-gui`** | 综合面板 | `rims-core` | `/rgui` 综合仪表盘、全插件 YAML 中文可视化编辑器、SWON 40 灾害权重矩阵、背包 Kit 录制器、大厅 1 号位钟表快速开房菜单（含个人 Kit 拖拽编辑器）+ 9 号位管理员附魔命令方块 |
| **`rims-pubb`** | 独立玩法 | `rims-core`（可选 `rims-loot`、`rims-trace`） | `y≈0` 纯虚空世界 31 模板 240×240 三阶段异步建图、跳伞空投（132 耐久鞘翅+缓降+3 烟花+铁砧）、粒子双边界毒圈与终局死斗、严格对齐原版爆率与 9 大品类权重的四档战利品、原版 4 种落地式陷阱 + 配方、死亡原地旁观 + 27 格尸体箱 |
| **`rims-swon`** | 独立玩法 | `rims-core`（可选 `rims-trace`） | 完整 40 种灾害（12 主刑 + 20 附加刑 + 8 条款）、可配置加权抽签、阶段预告、3 分钟终局等待 + 60 秒 DEATHMATCH |
| **`rims-duel`** | 独立玩法 | `rims-core`（可选 `rims-loot`、`rims-trace`） | 5 模式（Classic / Sumo / BuildUHC / Archer / Crossbow 诸葛连弩）、**27 格箱子选模式菜单**、双地图池（含 `river1` / `cake` 等 5 套 NBT 结构）、满 2 人提前发车、观战系统与伤害回复战报 |
| **`rims-bridge`** | 独立玩法 | `rims-core`（可选 `rims-trace`） | 5 段 NBT 结构拼接 113 格战桥（保留 `y=63` 海洋水面）、红蓝预选与自动平衡、阶梯补箭、进球复位与加时赛 |
| **`rims-fbo`** | 独立玩法 | `rims-core` | 3 模式（Random / To Death / To Top）、3 种 MapGen 49×49 擂台、5 秒自消失临时羊毛、天空补给与每分钟补装 |
| **`rims-colorparty`** | 独立玩法 | `rims-core` | 60×60 动态变碎棋盘、32 色块、逐轮塌陷淘汰 |
| **`rims-pit`** | 独立玩法 | `rims-core` | 随时直入 5 层环形天坑、YAML 持久等级/金币/转生、商店与 8 件不可破坏装备、跨玩法自动退坑 |

---

## ✨ 相比数据包版的核心增强

- **多玩法并行开房**：每个玩法拥有独立的开场计划槽与 BossBar，不同玩法可同时报名与运行；单名玩家不可同时报名多个房间；未开局 0 人自动取消、开局后 0 人先结算再结束；人数不足取消发车自动释放报名名单。
- **房间级准备音乐**：大厅准备曲仅播放给已报名该房间的玩家，互不串音。
- **全可视化配置与个人布局**：管理员通过 `/rgui` 即可可视化修改全部 11 个插件配置（附带中文说明）并热重载；普通玩家通过大厅 1 号位钟表右上角铁砧可自由拖拽保存自己专属的 Duel / FBO 快捷栏顺序。
- **完整生态对接**：支持 `PlaceholderAPI`（`%rims_*%`）、`TAB` 分世界计分板（大厅 / PUBB / 天坑）、`FancyNpcs` 大厅快捷交互 NPC、`MiniMOTD`、`LuckPerms` + `Vault`、`WorldEdit`。

---

## 🛠️ 本地构建

环境要求：**Java 25 LTS** + **Gradle 9.9.4**（在 `plugins/` 目录下执行）：

```bash
cd plugins
./gradlew build collectJars
```

Windows PowerShell：

```powershell
cd plugins
.\gradlew.bat build collectJars
```

构建完成后，全部 **11 个独立 `.jar`** 会统一输出至 `plugins/build/dist/`，按需复制到 Paper `26.4.1+` 服务端的 `plugins/` 目录即可。

### 推荐服务端插件组合

- **必需前置**：`Multiverse-Core`（5.9+）
- **推荐生态**：`PlaceholderAPI`、`TAB`、`LuckPerms`、`VaultUnlocked`、`MiniMOTD`、`FancyNpcs`、`FancyHolograms`、`EssentialsX`（含 Spawn / Chat）、`WorldEdit`、`WorldEditSelectionVisualizer`

---

## 📖 常用命令速查

| 分类 | 命令 | 说明 |
|---|---|---|
| **通用回城** | `/lobby`、`/hub` | 随时退出当前报名或旁观状态返回大厅 |
| **核心框架** | `/rims probe [all\|anomaly]` | 只读健康探针与异常自检 |
| | `/rims reload [plugin]` | 热重载全部或指定 RIMS 插件配置 |
| | `/rims signup join\|leave\|status` | 统一报名、退房与状态查询 |
| | `/rims plan status\|cancel` | 查看或取消当前开场计划 |
| | `/rims dim where\|back\|evacuate` | 维度查询、回大厅与全场地撤离 |
| **综合面板** | `/rgui`、`/rgui ops`、`/rgui item` | 打开综合配置面板 / 运维页 / 领取配置终端 |
| **战利品库** | `/rloot catalog\|pool\|list\|give\|register` | 浏览 28 神器图鉴、管理战利品池与自定义录入 |
| **伤害追溯** | `/trace panel\|last\|probe` | 查看伤害统计面板与上次对局战报 |
| **PUBB** | `/pubb start\|run\|join\|leave\|stop\|status` | 大逃杀报名、直开、控制与状态 |
| | `/pubb give <rocket\|trap\|interfere\|tracker>` | 调试发放火箭筒 / 原版 4 陷阱 / 干扰器 / 追踪指针 |
| **Duel** | `/duel mode`、`/duel start [模式]` | 打开 27 格箱子选模式菜单或直接指定模式开报 |
| | `/duel join\|leave\|spec\|unspec\|stop` | 报名、退报、观战与中止 |
| **战桥 / 色盲 / FBO / SWON / 天坑** | `/bridge`、`/colorparty`、`/fbo`、`/swon`、`/pit` | 均支持 `start / join / leave / stop / status`（详见 [`plugins/README.md`](plugins/README.md)） |

---

## 🔗 相关文档

- [`plugins/README.md`](plugins/README.md) — 插件模块结构、构建与完整命令手册
- [`docs/`](docs/) — 原数据包玩法规则、维度设计与历史验收文档
