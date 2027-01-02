# PUBB 地图生成旧版规格（D3 前置 · 只读抽取）

> 批次：**D3 前置 — 地图生成规则抽取**（只读，不改玩法代码）
> 来源：`main` @ `4985a3e1` 的 `data/pubb/function/mapgen/*`（45 个函数）+ `data/pubb/structure/*.nbt`（31 个结构）
> 目的：把旧版流程抽成可实现规格，供 D3 逐条对齐；**指不到出处的地方一律标 `NEEDS SPEC`**。

## 1. 结论摘要

| 项 | 实测值 | 出处 |
|---|---|---|
| 地图尺寸 | **240 × 240**（x,z ∈ **-120..119**，右下角 119 是 inclusive） | `run.mcfunction` 头注释 + `clear_step` |
| 网格 | **5 × 5 = 25 格**，每格 **48 × 48** | `run`（`#5=5`、`#48=48`、`#mg_expect=25`） |
| 格原点 | `x = -120 + (i % 5) * 48`，`z = -120 + (i / 5) * 48`，模板原点 = 结构最小角 | `step.mcfunction` |
| 模块数 | **31** 个模板，权重合计 **2477** | `modules.mcfunction` |
| Y 轴 | 每模块独立底面 y（68..104），全局 `mg_dy` + 模块 `dy` | `modules` / `step` |
| 清空范围 | **y 65..319**，225 根 16×16 柱 | `clear_step` + `clear` |
| 地基 | 每模块 65..`y-1` 填深板岩（替换空气），顶部 4 层换泥土 | `fill_module` |
| endfield 挖空 | 48×48、y 65..97，坐标 clamp 到 -120..119 | `carve_one` / `carve_fill` |
| 就绪标记 | `#map_ready rims_game = 1`，并通知 `rims:plan/ready` | `done` |
| 随机性 | `random value` + 加权扫描，**无 seed** | `roll` / `pick_one` |

## 2. 坐标系与边界

- 场地：`x,z ∈ [-120, 119]`，`240` 格；`forceload -120 -120 119 119`（16×16 = 256 区块，正好上限）。
- 水面固定 `y=64`（清空从 65 起，`all.mcfunction` 头注释明确「别把 64 的水面填掉」）；基岩在 `-64`。
- 格 i 的最小角由 `step.mcfunction` 计算，**不是格心**：`x=-120+(i%5)*48`、`z=-120+(i/5)*48`，长度 48。
- 越界钳制只出现在 `carve_one`：`+47` 后若 ≥120 压回 `119`（注释记录「旧场地右边界是 0，迁移时这两行没跟着改」，即这是一处**历史修正**）。
- 模板朝上/朝下：`place template` 的 y 即结构底面；`mg_rot=0` 不旋转，`=1` 时 0/90/180/270 随机。

## 3. 阶段流程（含 tick 预算）

| # | 阶段 | 触发 | 工作 | 预算 |
|---|---|---|---|---|
| 1 | CLEAR | `mapgen/all` 或 `mapgen/run` 起点 | 225 根 16×16 柱从 65 清到 319（`fill ... air`） | **1 根 / tick ≈ 11.25 s** |
| 2 | PLACE | `step`，i=0..24 | `pick` 加权抽模块 → `place template` | **每格 12 tick**；25 格 ≈ 15 s（不含重试） |
| 3 | AFTER_PLACE | 每格放置成功 | `fill_module`（地基）→ `indoor_at_job`（室内物资点）→ `pit_mark`（endfield 挖洞标记） | 同步 |
| 4 | RETRY | 放置失败入 `retry` 队列 | 逐条重放 | **1 条 / tick** |
| 5 | FINISH | `retry` 队列清空 | 硬验收：`mg_ok + mg_retry_ok == 25` 且 `mg_failed == 0` | 同步 |
| 6 | CARVE | FINISH 通过 | 对每个 `endfield_pit` 标记挖 48×48×33（y 65..97） | 同步（按标记数） |
| 7 | DONE | `carve` 末尾 `schedule ... 200t` | 令牌校验 → 清掉落物 → `#map_ready=1` → 通知开场计划 | **+200 t 延迟** |

### 3.1 失败与令牌

- 每轮建图把 `mg_gen` +1，`carve` 把当前值写进 `mg_gen_pending`；`done` 只认相等的令牌，
  「上一轮漏网的完成回调」会被 `return 0` 丢弃（`done.mcfunction` 首行）。
- `finish` 的验收是**硬**的：少一格或有失败残留 → `fail`，不挖、不宣布就绪、`#map_failed=1`、卸 forceload。
- `all` / `run` 在开头 `schedule clear` 掉上轮所有链（step/retry/carve/done/fill_under*），防叠图。
- 放置失败**只重试一次**（首次 + 重试），两次都失败即 `mg_failed`，整局失败。

## 4. 模块注册表（31 项，权重合计 2477）

| id | 模板 | 底面 y | 权重 w | indoor | pit |
|---|---|---:|---:|---|---|
| endfield | `pubb:endfield` | 98 | 50 | ✔ | **1b** |
| volcano | `pubb:volcano` | 102 | 50 | — | — |
| iceground | `pubb:iceground` | 86 | 50 | ✔ | — |
| pond | `pubb:pond` | 101 | 125 | ✔ | — |
| mountain | `pubb:mountain` | 102 | 125 | ✔ | — |
| jungle | `pubb:jungle` | 102 | 125 | ✔ | — |
| snowdin | `pubb:snowdin` | 103 | 125 | ✔ | — |
| kindom | `pubb:kindom` | 104 | 175 | ✔ | — |
| sand | `pubb:sand` | 102 | 175 | ✔ | — |
| dragon | `pubb:dragon` | 101 | 25 | — | — |
| ocean | `pubb:ocean` | 83 | 63 | — | — |
| cherry | `pubb:cherry` | 72 | 125 | — | — |
| spruce | `pubb:spruce` | 86 | 125 | — | — |
| white | `pubb:white` | 74 | 75 | — | — |
| stoneshore1 | `pubb:stoneshore1` | 97 | 38 | — | — |
| mushroom | `pubb:mushroom` | 68 | 94 | — | — |
| swampld / swamprd / swamplu / swampru | `pubb:swamp*` | 70 | 75 each | — | — |
| glacierld / glacierlu / glacierrd / glacierru | `pubb:glacier*` | 83 | 31 each | — | — |
| mangrovelt / mangrovert | `pubb:mangrove*` | 79 | 31 each | — | — |
| desertld / desertlu / desertrd / desertru | `pubb:desert*` | 68 | 88 each | — | — |
| brich | `pubb:brich` | 74 | 94 | — | — |

拼接组（swamp 2×2、glacier 2×2、desert 2×2、mangrove 2×1）**组内共用同一 y**，靠模块 `dy` 对齐接缝；
`modules` 头部注释把「同组同 y 不成立」写成了已知教训。

## 5. 资源清单

- 结构：`data/pubb/structure/*.nbt` **31 个**，与注册表一一对应（`brich`、`cherry`、`desert*`、`dragon`、`endfield`、`glacier*`、`iceground`、`jungle`、`kindom`、`mangrove*`、`mountain`、`mushroom`、`ocean`、`pond`、`sand`、`snowdin`、`spruce`、`stoneshore1`、`swamp*`、`volcano`、`white`）。
- 室内物资点：`data/pubb/function/mapgen/indoor/*.mcfunction` **8 个**（endfield、iceground、jungle、kindom、mountain、pond、sand、snowdin），用 `summon armor_stand` 在模块相对坐标落 `loot_indoor` 标记。
- 挖洞标记：`pit_mark` 在 `y=65` 落 `endfield_pit` armor stand。

## 6. 随机性：旧版**没有 seed**

`pick` 的抽取是 `execute store result score #mg_r run random value 1..<总权重>`，再按队首权重递减扫描
（`roll` + `pick_one`）；旋转也是 `random value 1..4`。**没有任何种子**，所以旧版两次建图不可能相同。

→ 方案 §7.4 的「**相同 seed 得到相同生成计划**」是**新需求**，不是旧版行为。实现时需要：
用带 seed 的 `java.util.Random` 生成计划、把 seed 记入报告与日志、并明确「seed 相同 ⇒ 计划相同」只覆盖抽取与旋转，
不覆盖模板内部内容（模板是固定 nbt）。

## 7. 旧版里的死代码与坑（实现时别照抄）

1. `fill_under{,2,3,4}.mcfunction` **没有任何调用者**（`git grep` 为空）；且 `all`/`run` 还主动 `schedule clear` 它们。
   真正的地基来自每模块的 `fill_module`。整段地下填充是历史残留。
2. 三个空文件：`indoor.mcfunction`（注释「已废弃，不要在这里恢复 if 链」）、`indoor_from_tpl.mcfunction`、`indoor_at.mcfunction`（都是「保留空文件避免旧引用报错」）。
3. `carve_one` 里的 `+47` 与 `119` 钳制是「旧场地右边界 0」的迁移修正，属于历史包袱；新实现应按 `-120..119` 直接算角落。
4. `all` 与 `run` 两条入口各自重复清理一遍 schedule（`all` 更全）；新实现应只有一个入口。
5. `done` 里还保留 `mg_autostart` → `state=3` → `pubb:zone/start` 的旧自动开场路径；
   新入口改走 `rims:plan/ready`。D4 接生命周期时只能选一条。
6. 清空是 `fill ... air`，**不是**区块重置；平台层（y=99 的 spawn 平台）不在这条流程里，由 Arena 侧单独维护。

## 8. 与当前 mapgen v0 的差距

| 项 | 旧版 | 当前 v0 |
|---|---|---|
| 尺寸 / 网格 | 240×240，5×5×48 | 无（只放 4 个固定坐标的 5×3×5 颜色 pad） |
| 模块数 | 31（权重 2477） | 4（`rims:blue/green/red/yellow`） |
| Y | 每模块独立 68..104 | 固定 `PLACEMENT_Y = 99` |
| 清空 | 65..319 分段 225 柱 | 无 |
| 地基填充 | 每模块 deepslate + 顶部 4 层 dirt | 无 |
| endfield 挖空 | 48×48×33 | 无 |
| 随机 | 无 seed 的加权抽取 | 无随机（固定 4 槽） |
| 失败处理 | 只重试一次，失败即整局失败 | 可重试 + `rebuild_required` |
| 就绪标记 | `#map_ready` + `rims:plan/ready` | 无 |

## 9. D3 的可实现输入（已确定）与待确认

**已确定，可直接实现**：尺寸/网格/格原点、31 模块表（tpl/y/w/indoor/pit）、清空范围与分段节奏、
地基规则（65..y-1 deepslate，顶部 4 层 dirt）、endfield 挖空范围与钳制、失败=整局失败、令牌语义。

**NEEDS SPEC（旧版有实现但语义未抽取/未确认）**：

1. `indoor/*.mcfunction` 的**具体点位**（8 个文件里的 armor stand 坐标）——需要逐条抄成数据表，不能在 Java 里重写坐标。
2. `carve_fill`（`fill x1 65 z1 x2 97 z2 air` 之外是否还有边界处理）。
3. 室内点位是 **`~` 相对坐标**，基准由 `indoor_at_job` 决定：`execute positioned $(x) $(y) $(z) run function $(indoor)`，
   即「模块最小角 + 模块底面 y」。新实现必须沿用同一基准，否则 8 组点位整体偏移（`pond` 的 `~42 ~10 ~23` 之类）。
   另：`pond.mcfunction` 注释写「模板权重 125/1000」，是旧总权重（现为 2477）的**过期注释**，坐标本身仍有效。
4. `carve` 之后 `schedule done 200t` 的**用意**（等区块/光照稳定？还是给掉落物清理留时间）。
5. 旧版「只重试一次」与方案 §7.4「失败步骤可重试」的差异取舍。

## 10. 复核命令

```bash
git show main:data/pubb/function/mapgen/modules.mcfunction   # 注册表
git show main:data/pubb/function/mapgen/step.mcfunction      # 格坐标与放置节奏
git show main:data/pubb/function/mapgen/clear_step.mcfunction # 清空分段
git show main:data/pubb/function/mapgen/after_place.mcfunction # 收尾三步
git show main:data/pubb/function/mapgen/finish.mcfunction    # 硬验收
git ls-tree -r --name-only main | grep '^data/pubb/structure/' # 31 个结构
```

## 11. D3-a 已实现：纯计划层（2027-01-02）

`modules/games/pubb/.../map/` 两个类，纯 Java、无 Minecraft 类型：

| 类 | 职责 |
|---|---|
| `PubbMapModules` | 把旧版 31 行 `modules append value` 逐字转成 `Module(id, templateId, baseY, weight, indoorFunction, pit)`，注册顺序即加权扫描顺序 |
| `PubbMapPlan` | `generate(seed, modules, randomRotation)` → 25 个 `Slot(index, moduleId, templateId, x, y, z, rotation, indoorFunction, pit)`；`xFor/zFor` 复刻 `-120 + (i%5)*48` |

**语义保真**：旧版用 `random value 1..totalWeight` 再按序递减 `w`，等价于「模块 M 占据 `w(M)` 个连续整数」；
新实现用 `Random#nextInt(total)+1` 走同一顺序，**概率不变**，只把随机源换成带 seed 的 `Random`。
旋转枚举按旧版映射 `1=none, 2=clockwise_90, 3=180, 4=counterclockwise_90`，默认 `NONE`（旧版 `mg_rot=0`）。

**测试**（`PubbMapPlanTest`，8 条）：网格几何与 240 覆盖、同 seed 同计划、不同 seed 不同计划、
20000 次抽取的频率落在 `w/total` 的容差内、旋转默认与随机、注册表 31 项/总权重 2477/只有 endfield 带 pit、非法输入。

**本层尚未接入运行时**：没有任何 tick 或命令调用它，执行层（D3-b）才是消费者。这是刻意的分层，不是死代码。

### 11.1 执行层（D3-b）必须先决定的两件事

1. ~~31 个结构模板怎么发~~ → **已决定并落地（2027-01-02）：打进模组**。
   `main:data/pubb/structure/*.nbt` 31 个文件（8,612,143 B）原样放进
   `modules/games/pubb/src/main/resources/data/pubb/structure/`；`rims-core` 的 jar 任务
   （`bundledModules` 合并各模块 `sourceSets.main.output`，含 resources）把它们带进最终 jar，
   打包后 **2.39 MiB**（8.6 MB 未压缩）。
   `verify_packaging.py` 两处随之调整：31 个条目登记进 `REQUIRED_DATA_RESOURCES`，
   `data/pubb/` 加进「运行期文件只允许这些根」的允许列表，`no-unlisted-bundled-data-resources`
   的检查面也从 `data/rims/` 扩到 `data/rims/` + `data/pubb/`（否则这 31 个文件不受登记约束）。
   实机证据：`place template pubb:mushroom -120 68 -120` → `Loaded template "pubb:mushroom" at -120, 68, -120`；
   `pubb:ocean` 同样成功；`pubb:nonexistent` → `There is no template with ID`（反例证明是真解析而不是静默放过）。
2. **8 组室内点位的坐标表**：`indoor/*.mcfunction` 里的 `~` 相对坐标必须抄成数据（基准 = 模块最小角 + 底面 y）。

其余执行层输入已在 §3/§9 明确：清空 65..319（225 柱 / 1 柱每 tick）、每格 12t、地基 `65..y-1` deepslate + 顶部 4 层 dirt、
endfield 挖 48×48×33、失败即整局失败、令牌与 `#map_ready`。
## 12. D3-b 纯逻辑部分已实现（2027-01-02）

| 类 | 职责 |
|---|---|
| `PubbIndoorPoints` | 8 个模块的 **45 个室内物资点**逐条转写（`Point(dx,dy,dz)`，基准 = 模块最小角 + 底面 y）；`forModule` / `forFunction` 两种取法；坐标必须落在 48×48 内 |
| `PubbMapBuild` | 按 tick 预算推进的状态机：CLEAR（225 柱、1 柱/tick）→ PLACE（25 格、间隔 12t，成功即 `fillModule` + 室内点位）→ 重试（1 条/tick，**只重试一次**）→ CARVE（1 个 pit/tick）→ DONE / FAILED |

世界操作全部走 `PubbMapBuild.Sink`（`clearColumn` / `placeSlot` / `fillModule` / `carve` / `spawnIndoorPoints`），
所以编排可以脱离服务器单测，Minecraft 侧只留一个适配器。

**与旧版的差异（有意）**：

1. `clear` 失败在旧版没有处理路径；这里记入 `failed`，建图最后判失败，但清空与放置仍会走完（不静默跳过）。
2. 最后一次放置后不再空等 12 tick（旧版 `schedule ... 12t` 在最后一格之后还会排一次），直接进入挖空阶段。
3. 挖空按 1 个 pit/tick 推进，而不是 `finish` 里一次性挖完。

**测试**（12 条）：`PubbIndoorPointsTest`（8 模块 / 45 点 / 两种取法 / 越界拒绝）与 `PubbMapBuildTest`
（清空先于放置、放置先于挖空、每格后紧跟 fill、相邻放置严格相隔 13 tick、首格落在第 226 tick、
放置失败重试一次后成功、两次失败即整局失败且不挖空、clear 失败不阻断但最终判失败、DONE 后 tick 为空、非法输入）。

### 12.1 还没做（D3-c）

1. **世界实现**：`Sink` 的 Minecraft 侧——`place template`、`fill`（清空/地基/挖空）、`summon armor_stand`（室内点位）。
2. **接线**：把 `PubbMapBuild` 挂到 tick 链（或 `PubbRuntime`）并给一个命令入口；当前 `/pubbgame build|rebuild` 仍是 v0。
3. **实机**：完整 240×240 一局建图（225 tick 清空 + 25 格 + 挖空）与一次中途失败恢复。
## 13. D3-c 已实现：世界实现与接线（2027-01-02）

| 类 | 职责 |
|---|---|
| `PubbMapWorldSink`（`games:pubb/runtime`） | `Sink` 的 Minecraft 侧：`fill ... air`（清空列 / 挖空）、`place template`（按 plan 的模板与旋转）、地基 `fill`（65..y-1 深板岩 + 顶部 4 层泥土）、`summon armor_stand`（室内点位，`loot_indoor` + `loot_point`）；方块写入用 `Block.UPDATE_CLIENTS`，与平台/v0 一致 |
| `RimsMapBuildHost`（`rims-core`） | 当前 run 的建图所有者：`start(server, seed)` 取 arena 并建 plan/sink，`tick(server)` 每 tick 推进一步（每 100 tick 记一行进度），完成/失败各记一行；`cancel()` 幂等；`SERVER_STARTED` 重置、`SERVER_STOPPING` 丢弃 |
| `/pubbgame map` / `mapstatus` / `mapcancel` | 操作入口；`map` 用 `System.nanoTime()` 生成 seed 并在聊天与日志里回显 |

### 13.1 实机（2027-01-02，26.4.1 专用服，jar `a95ec04e…`）

```
[RIMS] 建图开始：seed=917600（清空 225 柱 → 25 格放置 → 挖空，按 tick 推进）
[RIMS] map build finished: seed=917600 phase=DONE tick=540 clear=225/225 placed=25/25 retried=0 failed=0
```

- **540 tick ≈ 27 秒**完成整图（清空 225 tick + 25 格 × 13 tick + 挖空），与旧版预算一致；
- 探针（`forceload` 后）：`-120 200 -120` 是空气 ✅；`-120 70 -120` 是 **深板岩** ✅（地基生效）；
- `kill @e[type=minecraft:armor_stand]` 报 **Killed 60 entities** → 室内点位标记确实生成了（25 格里重复抽到的 8 个室内模块共 60 个点）。

### 13.2 实机抓到的问题（已修）

1. **命令参数把服务器启动打挂**：`LongArgumentType.longArg()` 和 Brigadier 的 `StringArgumentType.word()` 都被 Fabric 的命令树校验拒绝（`Invalid argument type`），异常发生在 `ReloadableServerResources` 构造期 → 服务器直接起不来。两次连续踩坑后改为**不带参数**，seed 自动生成并回显；带 seed 的命令入口需要原版参数类型，留待后续。
2. 建图不主动 `forceload`：写入会按需加载区块，探针要自己 `forceload` 才能读；旧版全程 forceload 240×240（256 区块，正好上限），新实现暂不占这 256 个常驻区块。

### 13.3 已知影响

- `/pubbgame map` 会清空 arena 的 **65..319**（旧版同样如此），**包括 y=99 的 spawn 平台**：建图后 `join` 仍会把人放到 (0,100,0)，那里现在是空气。正式玩法应改为「建图 → 跳伞/空投」而不是平地出生，属 D4 的范畴。