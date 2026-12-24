# FBO MapGen：仿 PUBB 的整图模块注册与随机抽取

`fbo:mapgen` 是 FBO 自己的小型模块化地图生成器，也是当前唯一启用的地图。它不修改 PUBB 的 `mapgen`；地图实现位于 `data/fbo/function/mapgen/**`，五个 `tags/function/map/*.json` 目前只登记地图编号 `1`（`fbo:mapgen/map/*`）。

## 1. 怎么用

管理员在聊天栏/命令方块执行：

```mcfunction
# 只读查看当前注册了哪些模块、总权重多少（向全服提示）
/function fbo:mapgen/registry_check

# 空闲时一键预览：预留区块 → 清空 fbo:arena → 按权重抽一个整图模块并建造
/function fbo:mapgen/all

# 随机地图编号 1 是当前唯一启用的地图；旧存档中的 0 会在加载时自动改回 1
/scoreboard players set map fbo_cfg 1
/function fbo:map/list
/function fbo:start/random
```

每次正式发车执行 `fbo:mapgen/run`，都会重新读取 `modules`、独立掷权重抽一个**整图模块**并建造。`all` 只用于手动预览/重建，不修改 `map fbo_cfg`、不启动对局；对局或报名中（`#state = 1..2`）会拒绝执行，避免擦场。现在只启用 `map=1`；旧存档的 `map=0` 或越界值在加载时统一改回 `1`，发车解析遇到未注册编号也会回退到 `1=mapgen`。

原编号 `0` 的 `classic49` 已停用：文件仍保留在 `maps/classic49/` 作为代码参考，但已从地图函数标签中移除，设置 `map=0` 会被改回 `1`。`mapgen` 只实现 `meta/build/spawn/spectate/info`，没有 `tick` 或 `cleanup`：生成是一次性 `fill/setblock`，下一局由核心 `arena/wipe` 清场。

## 2. 内置的 3 个整图模块

每个模块自带完整 49×49 台面和设施，不依赖其他模块，所以任意抽中一个都能独立开局。三个模块都满足：

- 8 个出生点脚下 y64 实心，脚/头 y65–66 为空；
- 主台面在 y63–64，淘汰线 `#fall_y = 56`；
- 没有白羊毛，不会和 FBO 临时羊毛清理冲突；
- 每条 `fill` 体积不超过原版 32768 上限（实测最大 2401），全图在 FBO 已预留的区块内。

| id | 名称 | 权重 | 生成函数 | 特色 |
|---|---|---:|---|---|
| `pillars` | 四柱竞技场 | 40 | `fbo:mapgen/arena/pillars` | 经典 49×49 深板岩/安山岩/石英台，四角 5×5 贯通缺口，四根 3×3×2 掩体柱 |
| `moat` | 环形护城河 | 30 | `fbo:mapgen/arena/moat` | 海晶石外环 + 中央石英岛，宽 3 格闭合护城河，四座 3 格宽桥横跨，中央四根 2 格高小柱 |
| `ziggurat` | 阶梯神庙 | 30 | `fbo:mapgen/arena/ziggurat` | 砂岩台 + 四角贯通缺口 + 中央三级红砂岩阶梯金字塔（15×15 → 9×9 → 3×3，顶层海晶灯） |

总权重 = 100，因此标准抽取概率是 40% / 30% / 30%；抽取使用 `random value 1..<总权重>`，每次发车独立。

## 3. 添加一个新的整图随机模块

不需要改任何核心函数，只要“复制一个模块函数 + 在注册表加一行”。

1. 在 `data/fbo/function/mapgen/arena/` 新建 `<你的id>.mcfunction`（可复制 `ziggurat.mcfunction` 改）。文件名用下划线/小写字母/数字，id 唯一。
2. 函数里只写整图建造命令。`function fbo:mapgen/run` 会包在 `execute in fbo:arena run function <fn>` 中执行，所以函数内的 `fill/setblock` 绝对坐标天然落在 `fbo:arena`。请遵守：
   - 整张图自行铺好台面，不依赖其他模块或上一局；核心已先 `arena/wipe`，不要自己再 wipe；
   - 主活动区/出生点留在 x/z `-24..24` 左右、y63 以上；所有方块必须在 x/z `-32..31`、y `-64..319` 已清空/预留区域内；
   - 每条 `fill` 的方块数 ≤ 32768（推荐切分到 ≤ 28672，留余量）；
   - 不要用 `minecraft:white_wool`（它被 FBO 临时羊毛逻辑占用并会被清）；不要依赖 `@s`、相对坐标、玩家、掉落物；不要修改分数/模式/状态，不要调用 `fbo:game/start`、`fbo:arena/wipe`；
   - 至少保证 `maps/classic49/spawn.mcfunction` 的 8 个坐标（也在 `fbo:mapgen/map/spawn.mcfunction`）脚下 y64 实心、y65–66 无方块；否则玩家会被卡住或掉下去。
3. 在 `data/fbo/function/mapgen/modules.mcfunction` 的 3 行 `append value` 后追加一行：

   ```mcfunction
   data modify storage fbo:mapgen modules append value {id:"temple",name:"沙漠神庙",w:20,fn:"fbo:mapgen/arena/temple"}
   ```

   - `id`：唯一短名，建议与函数文件名相同；
   - `name`：聊天栏显示名称；
   - `w`：正整数权重。总权重由求和函数自动计算，不需要手改任何总数或概率表；
   - `fn`：对应函数完整 ID（`data/fbo/function/mapgen/arena/temple.mcfunction` → `fbo:mapgen/arena/temple`）。
4. 在空闲世界执行：

   ```mcfunction
   /reload
   /function fbo:mapgen/registry_check
   /function fbo:mapgen/all
   ```

   `registry_check` 应显示模块数 +1、总权重相应增加；`all` 会清场并抽一张图（有随机性，建议反复跑几次或在测试世界确认新模块被抽中）。当前只启用 `map fbo_cfg=1`，正式 `start` 流程会自动抽取；不需要先跑 `all`。

### 3.1 文件职责

| 文件（`data/fbo/function/mapgen/` 下） | 作用 |
|---|---|
| `modules.mcfunction` | **唯一注册表**：清零并重建 `storage fbo:mapgen modules`，调用 `sum` |
| `sum.mcfunction` / `sum_one.mcfunction` | 递归累加每项 `w` 到 `#mg_total fbo_mapgen`、计数到 `#mg_count` |
| `pick.mcfunction` / `roll.mcfunction` / `pick_one.mcfunction` / `pick_hit.mcfunction` | 按权重抽取当前模块，完整条目写入 `sel`（供 `fn` 宏调用） |
| `run.mcfunction` | 重建注册表 → 抽取 → 广播模块名 → 在 `fbo:arena` 执行选中函数 |
| `build_selected.mcfunction` | 宏函数：`run` 把 `sel.fn` 复制到 `args.fn` 后以 `with storage fbo:mapgen args` 调用它，展开 `$(fn)` 并在 `fbo:arena` 执行 |
| `all.mcfunction` | 仅空闲时：预留区块 → `arena/wipe` → `run`（手动预览） |
| `registry_check.mcfunction` | 重建注册表并广播模块数量/总权重 |
| `arena/pillars.mcfunction` 等 | 具体整图模块（纯建造命令） |
| `map/{meta,build,spawn,spectate,info}.mcfunction` | 地图编号 1 的钩子：分别注册成功/建造/出生/观战/列表说明 |

生成器的状态都放在独立计分板 `fbo_mapgen` 与存储 `fbo:mapgen`（`modules/queue/sel/rng/...`），不占用 PUBB 的 `mapgen` 分数或存储，也不改 FBO 原 `fbo_tmp`、`fbo_cfg`、`fbo_state`。

## 4. 与“固定地图模板”怎么选

- 想提交一张**确定、手写**的新图：按 [FBO_地图接口.md](FBO_地图接口.md) 的第 5 节，复制 `maps/_template`，在 `data/fbo/function/maps/<name>/` 写 `meta/build/spawn/spectate/info`，在五个 `tags/function/map/*.json` 追加（建议用编号 2、3……）。这是静态地图。
- 想让 FBO **每局随机从多种场地抽一张**：用本文的 `fbo:mapgen` 整图模块，无需给每个随机模块单独注册地图编号；它们共用地图编号 1，由 `modules.mcfunction` 的 `append` 行决定候选池。
- 经典 `classic49` 已停用且不再登记。当前正式流程只使用编号 `1` 的 mapgen；`2+` 仍可按地图接口注册固定新图，但要增加随机场地时，直接把模块追加到 `modules.mcfunction` 即可。

## 5. 检查与排错

本仓库已做（2026-12-24，非实机）静态验证。请在仓库根目录运行包内检查：

```powershell
python tools/check_pack.py .
```

开发时的离线模拟还核对了：加入 MapGen 前的原有 79 个 FBO 函数哈希未变；新增 19 个函数全在 `mapgen/`；3 个模块权重合计 100（逐一 r=1..100 检查落点区间宽度=权重）；每个模块所有 fill 在预留区、体积 ≤32768、无白羊毛；8 个出生点对每个模块脚下实心且脚/头为空；五个 map 标签只追加了 `fbo:mapgen/map/*`。这些离线脚本不随数据包发布。

常见问题：

- **`registry_check` 总权重不对/缺模块**：检查新增的 `append` 行是否在 `modules.mcfunction`、`w` 是否正整数、`id/fn` 是否拼对；总权重必须 ≥1。`id` 重复不会报错，但会让 `pick` 的第一个同名项永远先命中，请保持唯一。
- **某个模块抽不到**：确认 `w` 大于 0、总权重正确；随机权重本来就是比例，不是每局轮流。可用 `all` 多试或用对照表在外部文档里记录概率。
- **新模块建出来缺块/掉进虚空**：检查是否在 `fbo:arena` 下写坐标、fill 是否超过 32768、是否覆盖了全部 8 个出生点 y64 实心层。`arena/wipe` 会先清掉所有方块，所以模块必须“从零铺完整张图”，不能只加装饰。
- **正式发车没随机地图**：确认 `/function fbo:map/list` 只显示编号 1，且 `/scoreboard players get map fbo_cfg` 显示 `1`（旧存档或手动设的 `0`/越界值会在 `/reload` 加载时自动改回 `1`；其他未注册编号在发车时回退到 `1=mapgen`）。发车需要至少 2 人报名、60 秒结束，或管理员调试入口。`mapgen/all` 只预览不选图；若仍无 `[FBO MapGen]` 广播，检查是否成功执行 `/reload` 并确认实际加载的数据包是包含 `mapgen/run` 修复与最新地图标签的版本。
- **看得到模块广播但场地没建出来，或日志报 `$(fn)` 相关错误**：宏函数必须通过带参数的调用展开。`run` 由 `all` 或地图钩子无参调用，而且 `fn` 要抽完才确定，所以不能在 `run` 里直接写 `$(fn)`；现在由 `run` 将 `sel.fn` 写入 `args.fn`，再执行 `function fbo:mapgen/build_selected with storage fbo:mapgen args`。修改抽取流程时请保留这条调用。
- **对局/报名中手工预览被拒绝**：这是保护；等 `state=0`。不要对正在进行的局执行 `fbo:mapgen/all`。
- **如何移除某个随机模块**：删除注册表对应的 `append` 行即可（对应 arena 文件可保留）；不要改 `sum/pick` 算法，除非你明确想换玩法。

说明：本机未启动 Minecraft 26.3 服务端，因此以上是静态 + 算法模拟验证；加载新函数/JSON 后仍需进游戏 `/reload` 实测 `registry_check`、`all` 和 `map fbo_cfg=1` 的一次真实发车。
