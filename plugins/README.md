# R.I.M.S. Paper 插件组（多模块工程）

本目录将 `RIMS_MCgameserver` 数据包按模块拆分为 **10 个独立的 Paper 26.4 插件**（Java 25 + Gradle 9.9.4），所有插件可按需独立装卸。

## 模块与依赖

| 插件 Jar | 类型 | 依赖 | 状态 |
|---|---|---|---|
| `rims-core` | 核心前置 | `Multiverse-Core` (5.9+) | ✅ 已实现（Plan / Signup / LobbyBar / Multiverse 多世界 / Music / Sidebar / GameRule / Transfer / Structure / Probe） |
| `rims-trace` | 独立模块 | 无（可选被各玩法接入） | ✅ 已实现（通用伤害追溯、ActionBar、淘汰公示、排行榜） |
| `rims-colorparty` | 独立玩法 | `rims-core` | ✅ 已实现（色盲派对） |
| `rims-pit` | 独立玩法 | `rims-core` | ✅ 已实现（天坑随时直入 + YAML 档案 + 商店 + 转生 + 自动退坑挂点） |
| `rims-bridge` | 独立玩法 | `rims-core`（可选 `rims-trace`） | ✅ 已实现（战桥 5 段 NBT 结构拼接 + 红蓝分队 + 阶梯补箭 + 加时赛） |
| `rims-duel` | 独立玩法 | `rims-core`（可选 `rims-trace`） | ✅ 已实现（5 模式、双地图池、观战系统、伤害与回复战报） |
| `rims-fbo` | 独立玩法 | `rims-core` | ✅ 已实现（3 模式、3 种 MapGen 擂台、临时羊毛与天空补给） |
| `rims-swon` | 独立玩法 | `rims-core`（可选 `rims-trace`） | ✅ 已实现（全部 40 种灾害、阶段时钟与预告、3 分钟终局等待 + 60 秒 DEATHMATCH） |
| `rims-pubb` | 独立玩法 | `rims-core`（可选 `rims-trace`） | ✅ 已实现（31 地形模块 240×240 生成、跳伞/缩圈/空投/死斗、4 档逐抽升档战利品、63 异色食物 + 火箭筒/陷阱/干扰器） |
| `rims-gui` | 综合面板 | `rims-core` | ✅ 已实现（综合控制总面板、通用 YAML 可视化配置编辑器、玩法快捷操作中心、终端菜单物品） |

## 构建方式

在 `plugins/` 目录下执行：

```bash
./gradlew build collectJars
```

Windows PowerShell：

```powershell
.\gradlew.bat build collectJars
```

构建完成后，全部 10 个独立 `.jar` 会统一汇总到 `plugins/build/dist/`，按需复制到 Paper 服务端的 `plugins/` 目录即可。

> **服务端前置插件**：运行 `rims-core` 需同时安装 `Multiverse-Core`（5.9+）；推荐搭配 `WorldEdit` 与 `WorldEditSelectionVisualizer` 用于地图选区与可视化编辑。

## 命令速查

- **综合配置面板 (`rims-gui`)**：
  - `/rgui`（别名 `/rimsgui`、`/rims-gui`）：打开综合控制总面板（左键编辑任意插件 `config.yml`，右键快捷控制玩法）
  - `/rgui item`：领取「R.I.M.S. 综合配置终端」下界之星（右键打开面板）
- **核心框架 (`rims-core`)**：
  - `/rims signup join|leave|status`
  - `/rims plan status|cancel`
  - `/rims music status|stop|lobby`
  - `/rims dim where|back|evacuate`
  - `/rims probe [all|anomaly]`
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
  - `/duel start [classic|sumo|builduhc|archer|crossbow]|join|leave|spec|unspec|stop|status`
- **天弃之子 (`rims-swon`)**：
  - `/swon lobby|start|join|leave|stop|status|debug disaster <name>`
- **PUBB 大逃杀 (`rims-pubb`)**：
  - `/pubb start|run|join|leave|stop|status|give <rocket|trap|interfere|tracker>|debug <mapgen|airdrop|nextphase>`
