# FBO 地图接口与新增地图指南

适用版本：2026-12-24 地图接口版（FBO，`data/fbo`，Minecraft Java 26.3 数据包）。

> 接口与模板已通过数据包静态检查；本文的命令和标签契约按 Minecraft Java 函数标签规则编写，但**新增地图的完整流程尚未在本机实机运行验证**。第一次接入新图时请按第 6 节逐项测试。

## 1. 接口思路

地图编号保存在 `fbo_cfg` 计分板的 `map` 键中。当前仅启用 `1 = mapgen`（每次发车随机抽整图模块）；原 `0 = classic49` 已停用并从 `tags/function/map/*.json` 移除，文件保留但不参与正式流程。旧存档的 `map=0` 或越界值在加载时统一改为 `1`。

当前还内置了编号 `1 = fbo:mapgen`（每次发车按权重随机抽一个整图模块的随机地图，见 [FBO_mapgen.md](FBO_mapgen.md)）。因此下文手工新图示例改用编号 `2`；`0`、`1` 都已占用，请从 `2` 起选未占用的编号。

正式发车时，`fbo:game/start` 依次做：

1. `fbo:map/resolve`：把 `map fbo_cfg` 快照为 `#map fbo_tmp`，调用 `#fbo:map/meta` 验证编号并取得淘汰线 `#fall_y`；越界或未注册时提示并回退 `1=mapgen`。
2. `fbo:arena/reserve_chunks`：为 `fbo:arena` 占区块。
3. `fbo:arena/wipe`：全量清空 FBO 的固定管理区并清掉非玩家实体。
4. `#fbo:map/build`：只执行当前地图的建造函数。
5. 清掉落物 → 发标签/装备 → `#fbo:map/spawn` 把玩家送入出生点 → 进入对局循环。

对局中只需要地图自己处理 `#fbo:map/tick`（可选）、`#fbo:map/spawn`（to_top 复活时按核心临时随机选择的槽位复用）和 `#fbo:map/spectate`（to_death 淘汰后用）；结束或中止时调用可选的 `#fbo:map/cleanup`。

**新增一张图不需要修改 `game/start`、`lobby/enter`、`tick_in_arena` 等核心函数**：创建一个自己的函数模块，再把它登记到 `data/fbo/tags/function/map/*.json` 即可。模板在 `data/fbo/function/maps/_template/`。

`classic49` 经典图也已迁到接口下，位于 `data/fbo/function/maps/classic49/`，可以直接当参考实现阅读。

## 2. FBO 管理区与地图硬边界

- 仅使用维度 `fbo:arena`。
- 地图只能建造在 **x = -32..31、z = -32..31、y = -64..319** 内。也就是 x/z 各 64 格、全维度高度 384 格。
- `arena/reserve_chunks` 固定 `forceload add -32 -32 16 16`（覆盖 x/z = -32..31 的全部方块），`arena/release_chunks` 负责移除。不要把可玩区域或出生点放到这之外。
- 发车前的 `arena/wipe` 会把上述整块区域全部填成空气，并执行 `kill @e[type=!minecraft:player]`。所以每局地图都从确定干净的 `fbo:arena` 开始；不需要自己清上一张图。
- 若不改核心，不能只靠注册标签突破这个区域或更换维度。需要更大的图时，要同时调整 `arena/wipe`（每段体积必须 ≤ 32768，按 y 切片）、`arena/reserve_chunks`/`release_chunks`，并重新核算性能与内存。
- 通用规则仍由 FBO 提供：最多 8 人、10 种标准掉落/补装、相同初始装备、两种模式（`to_death` / `to_top`）。地图接口只决定场地、出生点、观战点、淘汰线，以及可选的地图自己的逻辑。

## 3. 地图模块布局

推荐把一张图放在 `data/fbo/function/maps/<名字>/` 下。目录名不参与自动发现，真正生效靠第 5 步的标签登记；用清晰的英文小写名字即可。

| 文件 | 运行时是否必须 | 作用 |
|---|---:|---|
| `meta.mcfunction` | 是 | 声明该编号存在，设置 `#map_ok` 和 `#fall_y` |
| `build.mcfunction` | 是 | 在 `fbo:arena` 建地图 |
| `spawn.mcfunction` | 是 | 按 `fbo_slot` 处理 8 个出生点；发车用本局固定槽位，to_top 复活时核心会临时换成随机 1..8 槽位 |
| `spectate.mcfunction` | 是（建议） | 淘汰后安排观战位置 |
| `info.mcfunction` | 建议 | 给 `/function fbo:map/list` 输出一行地图介绍 |
| `tick.mcfunction` | 否 | 只在需要逐 tick 地图逻辑时注册 |
| `cleanup.mcfunction` | 否 | 终局/中止时清除地图自建实体或特殊方块 |

新图的函数名没有强制前缀，但建议全部放在自己的目录/命名空间下。经典参考图是 `fbo:maps/classic49/*`。

## 4. 钩子契约

### 4.1 通用守卫（除 `info` 外每个运行时钩子都要写）

标签会同时调用所有已登记的图；每张图的函数必须自己判断是否本轮活动图。**每个运行时钩子函数的第一条命令**建议固定为：

```mcfunction
execute unless score #map fbo_tmp matches <你的编号> run return 0
```

- `<你的编号>` 必须和 `map fbo_cfg` 中使用的整数一致。例如编号 2 就写 `matches 2`。
- `#map` 是发车时从配置得到的快照，对局中不会被计分板改动影响。
- `return 0` 只退出当前函数，不会中断函数标签里的其他函数。
- 注意：`#map` 是 `fbo_tmp` 计分板上的虚拟玩家 `#map`，不是 `map` 键本身。不要在钩子里重新读取 `map fbo_cfg` 绕过快照。

### 4.2 各标签

| 标签（`data/fbo/tags/function/map/…json`） | 调用时机 | 执行上下文 | 必须做的事 |
|---|---|---|---|
| `meta` → `#fbo:map/meta` | `fbo:map/resolve` 在发车前，清场之前 | 无固定维度 / `@s`；只适合写计分板和 storage | 守卫后设 `scoreboard players set #map_ok fbo_tmp 1`；用 `scoreboard players set #fall_y fbo_tmp <整数>` 设置淘汰线（可负数）。不读取、不操作世界。 |
| `build` → `#fbo:map/build` | `arena/reserve_chunks`、`arena/wipe`（或分 tick 清场）之后 | `fbo:arena`，无固定 `@s` | 守卫后只用绝对坐标/自己的 storage 建造，**成功时必须执行 `scoreboard players set #build_ok fbo_tmp 1`**（否则 `game/start` 会按建图失败中止发车）。不要 tp 玩家、不要读 `fbo_slot`、不要调用 `game/start` 或自建调度。核心之后会统一清掉落物、发装备、spawn。 |
| `spawn` → `#fbo:map/spawn` | `fbo:lobby/enter`（发车入图）以及 `fbo:mode/fall_top`（to_top 掉台立即随机复活） | `fbo:arena`，`@s` 是单个 `fbo_alive` 玩家；发车时 `fbo_slot` 为本局固定槽位，复活时核心临时将其换成随机 1..8，调用后恢复 | 守卫后按当前 `@s fbo_slot` 处理 1..8，把该玩家 tp 到对应安全出生点；可以给朝向。不要清背包/加效果/改模式，也不要依赖调用期间槽位的临时值做持久记录，核心在调用前后已经处理。 |
| `spectate` → `#fbo:map/spectate` | `fbo:player/eliminate`，已移出 `fbo_alive` 并切旁观之后 | `fbo:arena`，`@s` 是淘汰者 | 守卫后把该旁观者 tp 到不挡比赛、能看到场地的位置。不要改回冒险或复活。 |
| `tick` → `#fbo:map/tick` | 对局进行中每 tick，由 `fbo:event/tick` 调用；在 `event/tick`、`kit/tick`、`blocks/tick` 之前 | `fbo:arena`，无固定 `@s` | 可选。守卫后写自己的逻辑；要操作玩家需 `execute as @a[...]`。不要 `schedule` 自建循环（核心 tick 已驱动）。没有逐 tick 需求时不要在 `tick.json` 登记。 |
| `cleanup` → `#fbo:map/cleanup` | 终局 `game/cleanup` 或管理员 `game/stop`，已把参赛者送回主世界并置 state=0 之后 | `fbo:arena`，无固定 `@s` | 可选。守卫后清自己 summon 的实体、还原或移除特殊方块。核心随后会清掉落物、白羊毛与 marker；地图本体保留到下次发车前 wipe。不要释放区块/修改 `#state`。 |
| `info` → `#fbo:map/info` | `/function fbo:map/list` 时逐图调用 | `@s` 是执行列表命令的玩家；无固定维度 | 只输出介绍（`tellraw @s …`），列出编号和名字。**不要加 `#map` 守卫**，否则列表看不到这张图；不参与对局逻辑。 |

### 4.3 关键状态值

- `map fbo_cfg`：地图编号配置；当前只启用 `1=mapgen`，`0=classic49` 已停用，加载时 `0` 或越界值会改为 `1`。
- `#map fbo_tmp`：本次发车解析后的活动地图编号；所有运行时钩子只用它。
- `#map_ok fbo_tmp`：`resolve` 每次调用前清零；被匹配图的 `meta` 设 `1` 表示注册成功。
- `#build_ok fbo_tmp`：`game/start` 调用 `#fbo:map/build` 前清零；活动图的 `build` 建造成功时设 `1`，否则发车中止并保留统一报名名单（`rims_signup_pending` / `rims_signup_game=5`；旧 `fbo_pending` 已废弃）在主世界。
- `#fall_y fbo_tmp`：淘汰线。每 tick 玩家 `fbo_py`（整数 Y）`<= #fall_y` 时：
  - `to_death` → `player/eliminate` → `spectate`；
  - `to_top` → `mode/fall_top` 计分、临时随机选 1..8 槽位并调用 `spawn` 立即复活，随后恢复本局固定槽位。
- `fbo_slot`：参赛者槽位 1..8，由 FBO 分配，地图只读。发车时是固定槽位；`to_top` 复活调用 `spawn` 的瞬间会被核心临时改为随机槽位，调用结束后恢复，因此 `spawn` 每次只需处理当前值。
- `fbo_alive`：存活参赛者标签。进图/复活均以它为 `@s`。
- `#state fbo_state=1`：对局中；`tick` 钩子只会在这时由核心调用。
- `#mode fbo_tmp`：本局实际模式，0=`to_death`，1=`to_top`；只读，不要在地图钩子里改。

### 4.4 地图自己的状态怎么存

- 想存分数：新建带前缀的记分板目标，例如 `fbo_map_sky_timer`，并在 `meta`/`build` 初始化；不要往 `fbo_tmp`/`fbo_cfg` 新造通用键。
- 想存字符串/坐标：用 `storage fbo_map:sky` 之类的独立 storage。
- 如果要在地图间切换时不串味：`build` 重置自己的分数/标签/实体；`cleanup` 清掉自定义实体和标签。核心的 `wipe` 会清掉所有非玩家实体，所以最迟下一次发车也会被清干净。

## 5. 从模板新增一张地图

下面以新增编号 `2`、目录名 `skybridge` 为例。`999` 只是模板占位编号；**请用未占用的编号**（`0` classic49、`1` 随机地图已占用，建议 `2..998`），并确保不同图的编号不重复。

### 第 1 步：复制模板

在仓库根目录执行（或直接复制目录）：

```powershell
Copy-Item -LiteralPath 'data/fbo/function/maps/_template' `
  -Destination 'data/fbo/function/maps/skybridge' -Recurse
```

目录里的 `_template` 本身**不登记到任何标签**，不会被运行，也不会出现在 `map/list`。

### 第 2 步：替换占位编号和占位内容

在新建目录的所有文件中，把：

```mcfunction
execute unless score #map fbo_tmp matches 999 run return 0
```

改成：

```mcfunction
execute unless score #map fbo_tmp matches 2 run return 0
```

然后把内容替换成你的地图：

1. `meta.mcfunction`：保留守卫；保留 `scoreboard players set #map_ok fbo_tmp 1`；把 `fall_y` 改成你需要的高度。淘汰线应低于出生点脚底 Y；例如站在 y=70 的场上，可设为 62。
2. `build.mcfunction`：模板的 9×9 石台只是最小示例。用 `fill`/`setblock`/`function` 建自己的地图，建造成功后执行 `scoreboard players set #build_ok fbo_tmp 1`（模板已包含该行与 `return 1`）。建议分层、重复调用保持幂等（同一个种子/状态得到同一张图，不残留状态）；每次 fill 的体积 ≤ 32768。所有坐标必须在第 2 节的范围内。不要调用 `fbo:arena/wipe`、`fbo:arena/build` 或 `fbo:game/start`。
3. `spawn.mcfunction`：模板中是 9×9 示例台的 8 个示例点。务必为 `fbo_slot=1..8` 各给一个安全、站得住的出生点。`tp @s <x> <y> <z> <yaw> <pitch>` 里的 y 是**脚底**坐标（站在方块顶面时 y = 方块顶面的上一格，例如台面方块 y=63 则人站在 y=64）。
4. `spectate.mcfunction`：模板用 `tp @s 0.5 72 0.5 0 90`；改成适合你地图尺寸的高空/看台视野。
5. `tick.mcfunction` / `cleanup.mcfunction`：只有需要时才保留并登记。模板里 `tick`/`cleanup` 只有守卫+`return 0`，没有实际逻辑。不需要时不要登记到对应 JSON 即可（留文件不影响）。
6. `info.mcfunction`：替换显示编号、名字和一句话介绍；不要加 `#map` 守卫。

经典图 `classic49` 的 `build/spawn/spectate` 是完整的生产参考；模板的示例则故意最小化，便于确认接口链路。

### 第 3 步：登记到函数标签

编辑以下 5 个**必需**文件；它们现在都已有 `classic49` 与 `mapgen` 的登记行，**追加**你的函数即可，不要删除已有条目：

| 文件（相对 `data/fbo/tags/function/map/`） | 要追加的条目 |
|---|---|
| `meta.json` | `"fbo:maps/skybridge/meta"` |
| `build.json` | `"fbo:maps/skybridge/build"` |
| `spawn.json` | `"fbo:maps/skybridge/spawn"` |
| `spectate.json` | `"fbo:maps/skybridge/spectate"` |

如果想出现在 `map/list`：

| 文件 | 要追加的条目 |
|---|---|
| `info.json` | `"fbo:maps/skybridge/info"` |

只有实现了可选钩子才改以下两个文件（默认是空数组，不要为了接口完整性硬塞模板）：

| 文件 | 条件 | 要追加的条目 |
|---|---|---|
| `tick.json` | 新图有逐 tick 逻辑 | `"fbo:maps/skybridge/tick"` |
| `cleanup.json` | 新图有自定义清理 | `"fbo:maps/skybridge/cleanup"` |

示例：加入 `skybridge` 后的 `meta.json`

```json
{
    "values": [
        "fbo:maps/classic49/meta",
        "fbo:maps/skybridge/meta"
    ]
}
```

其余 `build.json`/`spawn.json`/`spectate.json`/`info.json`/`tick.json`/`cleanup.json` 按同样格式追加。**键路径必须和文件实际位置一致**：`data/fbo/function/maps/skybridge/build.mcfunction` 对应 `fbo:maps/skybridge/build`。

### 第 4 步：检查并选择

1. 把仓库的 `data/fbo/**` 部署到游戏存档对应数据包的 `data/fbo/**` 目录；如果只改函数或标签，在游戏内 `/reload` 即可，不必重启世界（新增维度仍需重启世界）。
2. 运行仓库静态检查（至少确认 JSON 与标签引用无误）：

   ```powershell
   python tools/check_pack.py .
   ```

3. 在聊天栏查看并选择（需管理员权限或在服务端执行）：

   ```mcfunction
   /function fbo:map/list
   /scoreboard players set map fbo_cfg 2
   /function fbo:status
   ```

   `map/list` 应显示 `地图 0 classic49`、`地图 1 · mapgen（随机模块）`，以及你的 `地图 2 …` 一行。`status` 应显示空闲时 `地图编号：2`（这是在你已经把 `map fbo_cfg` 设为 2 之后）。

4. 开启一局：

   ```mcfunction
   /function fbo:start/random
   # 或 /function fbo:start/to_death  /function fbo:start/to_top
   ```

   之后按正常 60 秒报名流程发车。地图在真正 `game/start` 时解析并快照；建议在开启报名前选好 `map`，不要在对局中改配置来换图。

5. 当前不使用经典图：`classic49` 已从标签移除，填 `map fbo_cfg=0` 也会在加载时改回 `1`；若填了没有注册的编号（如 `99`），发车时聊天栏会提示未注册并回退到 `1=mapgen`。要新增可玩地图，应注册新的固定图或把场地加入 `mapgen` 随机池。

## 6. 接入新图后的最小验收

请在 Minecraft 26.3 中实际跑一遍；以下是地图作者需要确认的清单，静态检查不能替代实机：

1. `/reload` 后 `/function fbo:map/list` 能看到 `classic49` 和新图；日志无函数/JSON 加载错误。
2. 设为新图编号，`status` 显示对应编号；发车后 `/function fbo:status` 显示地图编号为新图编号。设一个不存在的编号，发车会提示并回退到当前启用图 1（MapGen）。
3. 进图时 8 个槽位都在你设计的出生点、脚底站得住、不卡方块；`to_top` 掉到 `fall_y` 以下时会在随机一个安全出生点复活且 `fbo_py` 立刻更新为实际高度（`mode/fall_top` 现在调用 `player/probe_height`，不再写死 65）。
4. `to_death` 掉到 `fall_y` 以下会被淘汰并切旁观，视角由 `spectate` 钩子送到你的观战点；最后存活/`stop` 后玩家回主世界并清理正常。
5. 有自定义实体/方块逻辑时，确认 `tick` 在发车后开始执行、终局/stop 后 `cleanup` 执行且不报错。停一局再开另一张图，确认上一张图的方块和实体没有残留（核心 `arena/wipe` 负责）。
6. 换回地图 0，经典图仍完全正常；换回默认的 1 则每次发车应随机抽整图模块并出现 `[FBO MapGen]` 广播；`/function fbo:start/*` 三模式、点击报名不受影响。

## 7. 常见问题

- **`map/list` 看不到新图**：检查 `info.json` 是否追加、路径是否拼对、`info` 是否被错误加了 `#map` 守卫。
- **发车提示未注册并回退 1**：检查 `meta.json` 是否包含 `meta` 函数、`meta` 里的编号是否等于配置编号、守卫后是否真的执行到 `#map_ok=1` 和 `#fall_y` 设置。编号对不上、守卫写错、`meta` 函数报错或路径错都会触发回退到 `1=mapgen`。
- **地图未生成/玩家掉虚空**：确认 `build` 的守卫/编号、`build.json` 已登记、命令坐标在管理区，且 `build` 没有依赖 `@s` 或相对坐标。当前唯一启用 `map=1`（MapGen），可先直接 `ministerstart` 看是否出现 `[FBO MapGen]` 广播与模块建造；新增的固定图则用编号 2+ 对比日志。
- **新图玩家掉进虚空/没到出生点**：检查 `spawn.json`、`spawn` 里的编号守卫、`fbo_slot` 1..8 是否全部覆盖。`to_top` 复活也走同一个 spawn 钩子。
- **每 tick 逻辑没跑**：确认对局确实已发车（state=1）、`tick.json` 已登记该函数、函数有编号守卫并已 `/reload`。
- **淘汰后没换位置**：检查 `spectate.json` 和 `spectate` 守卫/坐标。默认图是最小参考。
- **新图改了方块却终局后仍看见旧图**：这是设计行为——终局/stop 只清通用掉落物和白羊毛，地图本体留到下一次 `game/start` 的 `arena/wipe` 才清空；下一次发车若仍是别的图就会看到干净重建。
- **两个图用同一个编号**：会在列表出现两个同编号条目，并且两个 `meta/build/spawn/...` 都可能执行。请确认编号唯一。
- **模板的 `_template` 会运行吗**：不会；它不在任何标签里。注册后请保留模板 999 原样供以后复制，不要直接把 999 改成活动编号。

## 8. 与旧入口的兼容关系

- `fbo:arena/build` 现在只是兼容别名：需要用已解析的 `#map`，并转调 `#fbo:map/build`。正式流程由 `game/start` 直接调用标签；新地图不要修改它。
- `fbo:lobby/enter` 保留原函数名，但内部只负责把每个 `fbo_alive` 交给 `#fbo:map/spawn`；八点坐标已迁到 `maps/classic49/spawn.mcfunction`。
- 淘汰观战坐标已从 `player/eliminate` 移到 `maps/classic49/spectate.mcfunction`；淘汰线从 tick 里写死的 56 改为每局 `#fall_y`。
- `fbo:blocks/clear_all` 仍用于终局/stop 后清理整区白色羊毛与追踪标记；发车前的全量清空改由 `fbo:arena/wipe` 完成。
- FBO 扩展事件 `fbo:event/on_start`、`on_eliminate`、`on_finish` 仍在，未改变用途；地图专属逻辑优先用上面的 `#fbo:map/tick` / `cleanup`，不要占用事件钩子后忘记用 `#map` 守卫。

## 9. 随机整图模块：`fbo:mapgen`（2026-12-24 追加）

除了上文“新编号 + 手写固定图”的方式，还可以把多种场地做成整图模块，交给 `fbo:mapgen` 在**每次发车时按权重随机抽一张**。它已经以编号 `1` 注册到五个 `map/*.json` 标签（`meta/build/spawn/spectate/info` 目前都只登记 `fbo:mapgen/map/*`），并且是当前唯一启用的地图；`classic49` 文件保留但已停用，不再登记。

- 内置模块：`pillars`（四柱竞技场，40）、`moat`（环形护城河，30）、`ziggurat`（阶梯神庙，30）。
- 注册表：`data/fbo/function/mapgen/modules.mcfunction`，每个模块一条 `append value {id,name,w,fn}`。
- 手动预览：`/function fbo:mapgen/all`（只允许 `#state=0` 空闲时；预留区块 → 全清 `fbo:arena` → 抽取并建造）。只读统计：`/function fbo:mapgen/registry_check`。
- 正式使用：`/scoreboard players set map fbo_cfg 1` 后正常走 `start` → 报名 → 发车；每次 `game/start` 的 build 标签调用 `fbo:mapgen/run`，随机结果写入 `storage fbo:mapgen sel` 并广播模块名。
- **添加新随机场地的完整步骤、字段说明、坐标/出生点安全约定、排错与自检命令见 [FBO_mapgen.md](FBO_mapgen.md)。** 添加一个模块只需要新增一个 `mapgen/arena/<id>.mcfunction`（**函数末尾必须显式写 `return 1`**，否则 `mapgen/run` 会判定建图失败并中止发车）并在 `modules.mcfunction` 追加一行，无需复制整套地图钩子，也不要改 `game/start` 等核心函数。
- 当前启用的地图：仅编号 `1` 的 `mapgen` 会按权重随机抽一个 `mapgen/arena/<id>.mcfunction` 模块；`0` 不再登记，`2+` 可留给 `maps/_template` 方式的固定图（如以后需要）。若想让新地图参与随机抽取，直接把建造逻辑写成 `mapgen/arena/<id>.mcfunction` 并在 `mapgen/modules.mcfunction` 追加一行。
