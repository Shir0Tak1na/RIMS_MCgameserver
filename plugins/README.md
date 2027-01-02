# R.I.M.S. Paper 插件组（多模块工程）

本目录将 `RIMS_MCgameserver` 数据包按模块拆分为 **11 个独立的 Paper 26.4.1 插件**（Java 25 + Gradle 9.9.4），所有插件可按需独立装卸。

## 模块与依赖

| 插件 Jar | 类型 | 依赖 | 状态 |
|---|---|---|---|
| `rims-core` | 核心前置 | `Multiverse-Core` (5.9+) | ✅ 并行 Plan / Signup（取消自动释放名单）/ LobbyBar / Multiverse 多世界 / 房间级 Music / Sidebar / GameRule / Transfer / Structure / PAPI `%rims_*%` / `/lobby` `/hub` / 个人布局 / Probe |
| `rims-trace` | 独立模块 | 无（可选被各玩法接入） | ✅ 通用伤害追溯、ActionBar、淘汰公示、排行榜 |
| `rims-loot` | 独立武器库 | `rims-core` | ✅ 28 件原数据包神器/武器（诸葛连弩、筑墙砖等）、自定义物品录入 `/rloot register`、命名战利品池与动态未开箱潜影盒 |
| `rims-gui` | 综合面板 | `rims-core` | ✅ `/rgui` 综合控制总面板、全配置中文 YAML 编辑器、SWON 40 灾害矩阵、Kit 录制器、大厅钟表开房菜单（含个人 Kit 拖拽编辑）与管理员附魔命令方块 |
| `rims-colorparty` | 独立玩法 | `rims-core` | ✅ 色盲派对（60×60 动态变碎棋盘、32 色块、逐轮坍塌） |
| `rims-pit` | 独立玩法 | `rims-core` | ✅ 天坑（随时直入、YAML 档案/等级/转生、商店、8 件不可破坏装备、跨玩法自动退坑） |
| `rims-bridge` | 独立玩法 | `rims-core`（可选 `rims-trace`） | ✅ 战桥（5 段 NBT 结构拼接、保留 `y=63` 水面、红蓝分队、阶梯补箭、加时赛） |
| `rims-duel` | 独立玩法 | `rims-core`（可选 `rims-loot`、`rims-trace`） | ✅ 1v1 单挑（5 模式、27 格箱子选模式菜单、双地图池 5 套 NBT、诸葛连弩、观战、战报结算） |
| `rims-fbo` | 独立玩法 | `rims-core` | ✅ Force Back Others（3 模式、3 种 MapGen 49×49 擂台、临时羊毛与天空补给） |
| `rims-swon` | 独立玩法 | `rims-core`（可选 `rims-trace`） | ✅ 天弃之子（40 种灾害加权抽签、阶段预告、3 分钟终局等待 + 60 秒 DEATHMATCH） |
| `rims-pubb` | 独立玩法 | `rims-core`（可选 `rims-loot`、`rims-trace`） | ✅ PUBB 大逃杀（`y≈0` 纯虚空 31 模板三阶段建图、原版跳伞/双边界毒圈/空投/死斗、对齐原版爆率与 9 类权重战利品、原版 4 种落地式陷阱与配方、死亡原地旁观 + 27 格尸体箱） |

## 构建方式

在 `plugins/` 目录下执行：

```bash
./gradlew build collectJars
```

Windows PowerShell：

```powershell
.\gradlew.bat build collectJars
```

构建完成后，全部 11 个独立 `.jar` 会统一汇总到 `plugins/build/dist/`，按需复制到 Paper 服务端的 `plugins/` 目录即可。

> **服务端前置插件**：运行 `rims-core` 需同时安装 `Multiverse-Core`（5.9+）；推荐搭配 `PlaceholderAPI`、`TAB`、`LuckPerms`、`VaultUnlocked`、`MiniMOTD`、`FancyNpcs`、`WorldEdit` 等插件。

## 命令速查

- **通用快捷指令 (`rims-core`)**：
  - `/lobby`、`/hub`：随时返回大厅并清理当前报名/旁观状态
  - `/rims signup join|leave|status`
  - `/rims plan status|cancel`
  - `/rims music status|stop|lobby`
  - `/rims dim where|back|evacuate`
  - `/rims reload [plugin]`
  - `/rims probe [all|anomaly]`
- **综合配置面板 (`rims-gui`)**：
  - `/rgui`（别名 `/rimsgui`、`/rims-gui`）：打开综合控制总面板
  - `/rgui ops`：打开服务器运维快捷页
  - `/rgui item`：领取配置终端物品
- **战利品与特色武器库 (`rims-loot`)**：
  - `/rloot`、`/rloot catalog`、`/rloot pool`、`/rloot list`
  - `/rloot give <id> [amount]`、`/rloot register <id>`
- **伤害追溯 (`rims-trace`)**：
  - `/trace panel`、`/trace last`、`/trace probe`
- **色盲派对 (`rims-colorparty`)**：
  - `/colorparty start|test|join|leave|stop|status|debug build|debug skip`
- **天坑 (`rims-pit`)**：
  - `/pit start|join|leave|shop|prestige|stop|status`
- **战桥 (`rims-bridge`)**：
  - `/bridge start|test|join|leave|team red|blue|clear|stop|status|debug build`
- **FBO (`rims-fbo`)**：
  - `/fbo start [random|to_death|to_top]|ministerstart|join|leave|stop|status`
- **1v1 单挑 (`rims-duel`)**：
  - `/duel mode [player]`：打开 27 格箱子选模式菜单
  - `/duel start [classic|sumo|builduhc|archer|crossbow]|join|leave|spec|unspec|stop|status`
- **天弃之子 (`rims-swon`)**：
  - `/swon lobby|start|join|leave|stop|status|debug disaster <name>`
- **PUBB 大逃杀 (`rims-pubb`)**：
  - `/pubb start|run|join|leave|stop|status|give <rocket|trap|interfere|tracker>|debug <mapgen|airdrop|nextphase>`
