# 变更记录

## 未发布 — 2026-12-16 · 修：色盲派对重铺棋盘的间隙会让存活玩家掉下去

**症状**：第一回合站对颜色活下来的人，到第二回合开始后会掉下去 / 被卡进新地板；第 3 回合起必定全员出局（判平局）。

**原因**（`arena/regen` 第一行）：`round/next` → `arena/regen` 先用 `fill -30 200 -30 29 200 29 air` 把整层清空，然后才每 tick `gen_batch` 10 个色块。存活玩家还站在旧的目标色块上，整层一空就开始下落，而重铺要 `ceil(#n_chunks / 10)` tick：

| 回合 | S | #n_chunks | 重铺 tick | 脚底 Y（201 起落）→ 开始计时那 tick 的 cp_y |
|---|---|---|---|---|
| 2 | 3 | 49 | 5 | 199.86 → 199（陷进补回来的地板 1.15 格） |
| 3 | 2 | 100 | 10 | 196.94 → 196 ≤ #fall_min 197，直接淘汰 |
| 4+ | 1 | 400 | 40 | 150.67 → 150，全员出局 |

第 2 回合的 1.15 格虽还没到 `#fall_min`，但 `round/start` 同一 tick 的 `round/tick` 会把 `cp_y` 记成 199，人卡在 y=200 的新地板里；下一次塌陷方块一消失就掉到淘汰线以下 → 仍然判平局。

**改法**：`arena/regen` 不再先清空整层。新棋盘本来就会铺满 20×20 格（`n=ceil(20/S)`、边缘 `w=min(S, 20−c·S)` 收窄、Σw=20），逐块 `fill replace` 直接覆盖旧块 —— 玩家脚下的旧目标色块会一直垫到被新块替换，整段重铺期间脚下都有实心方块。首局 `arena/build` 的整列清空（玩家还没入场）和 `round/collapse` 的正常消色不动。

**验证**：按 `gen_one` 的坐标公式枚举 S=1..24，20×20 格恰好每格覆盖 1 次；重铺路径里不再有 `fill … air`。

---

## 0.8.0 — 2026-12-15 · 伤害追溯：结算重做、独立命名空间 `trace:`、战桥接入

> 本轮迭代用 `snapshot YYYY/MM/DD HH:MM:SS` 区分（进游戏 `/reload` 后聊天栏最后一行），**12 项回归全部通过后定为 0.8.0**。
> 下一轮迭代仍按同一规矩：先打快照，全过再升号。

### 一、重做伤害结算

原来只有“伤害量 + 武器”，看不到双方各自的加成、看不到各自打了多少、也看不出为什么是这个数。整条链重做后提成独立命名空间 `trace:`，`pubb:` 只留 4 个文件的适配层。

- **掉血采样改成“伤害瞬间记录”**：`entity_hurt_player` 成就里立刻算 `上一 tick 快照 − 当前(生命/吸收)`。原来每 tick 对比血量的做法**拿不到致死那一击**——`doImmediateRespawn` 会当场把血补满，采样只看到 20。同一 tick 连挨两下也不会重复计（每段之后刷新快照）。
- **攻击侧拆解**：不再按背包数量乘硬编码系数，直接 `attribute ... modifier value get` 读 `minecraft:base_attack_damage` / `pubb:ingot_sword` / `rims:tint_flint`，再加力量（每级 +3，不在属性里），剩余一律落进“余”。算出 `基 / 剑 / 锭 / 燧 / 力 / 余`。
- **防御侧拆解**：`minecraft:armor` / `armor_toughness` / `resistance` 等级 / `AbsorptionAmount`，护甲减免按原版公式 `red = min(20, max(a/5, a − d/(2+t/4)))`、`减免 = red/25` 推演（×1000 整数运算）。
- **推演 + 差额**：`预计 = 有效攻 × 护甲系数 × 抗性系数 − 吸收`，`差额 = 实测 − 预计`。差额如实标注来源（暴击 / 蓄力 / 附魔 / 取整），不摊回某一项。
- **环境伤害也带抗性折算**：摔落/岩浆/窒息不吃护甲，但 `抗性提升` 照样递减。`env_calc` 反推抗性前的原始伤害，显示 `受到 6.4 摔落（环境）抗性 I −20% ← 原始 8.0`；虚空 / 致命伤害属于 `bypasses_resistance`，不打折也不反推。
- **双向伤害**：每人 `trace_out/trace_in`（本局）与 `trace_oo/trace_oi/trace_oh/trace_opp`（对当前对手）。淘汰公示的“交锋”两行**两边各记各的**，不互相推断；对方 `trace_opp` 不是自己时显示 0，第三人插手不会串账。
- **三个视图**：每击 actionbar（命中侧 / 受击侧各一行，含拆解）；淘汰公示扩成 9 行；`/trigger trace_panel set 1|2` 面板 + `/trigger rims_help set 5` 索引页。
- **`stats/attack_panel` 改用同一份拆解**，顺手修掉旧面板把**异色燧石算成 0.27/个（实际 0.027）的 10 倍误差**，补“其他残差”一行。
- **删除**：`damage/{check,tick}`、`killfeed/{hp,damage,credit,hit,msg_hit,msg_hurt,msg_kill,weapon}`；`damage/{show,number,clean}` 保留（飘字仍是那套 text_display）。`kf_hp`/`kf_last`/`kf_dmg`/`rims_hp_last` 不再写入但 objective 保留。
- **清零补漏**：`game/lobby`、`game/run`（跳大厅开局原来不清 kf_*）、`game/join_match`。

### 二、提成独立命名空间 `trace:`

- **`trace:` 35 个函数**：`tick flush hurt hit attack side_atk side_def calc env_calc weapon zero fmt fmt1 fmt10 save meta build msg_hit msg_hurt msg_hurt_e msg_hurt_er msg_kill kill last panel panel_self dispatch reset reset_one probe help load cfg call_hook cause`（+ 本轮新增 `call_hook_k`）
- **五个挂点**：`tag=trace_on`（追踪谁）、`trace_id`（玩家编号）、`trace_att`（受伤窗口 2 tick 内谁打的）、`function trace:hurt`（伤害瞬间）、`trace:reset`（开局清零）
- **钩子 + 文案来源**（`trace:data cfg`，每次 reload 重置，玩法必须重写）：`hook_weapon` / `hook_float`（无参，走 `call_hook`）、`hook_kill`（宏函数，参数 `trace:data k`，走 `call_hook_k`）、`cause`（伤害类型文案从哪个 storage 抄）
- **PUBB 适配层 `pubb:trace_adapt/`**：`load`（写 cfg）、`weapon`（锭刀 / 连弩）、`float`（复用飘字，自带 `if dimension pubb:arena`）、`kill`（带“剩余人数”的淘汰播报）
- **追踪名单自愈**：`pubb:game/flow` 每 tick 让 `trace_on` 跟着 `alive` 走；漏标不会静默失效
- **改名**：`storage pubb:trace` → `trace:data`；`rims_tr_vals`/`rims_trace` → `trace_vals`/`trace_panel`；`tr_*`（12 个）→ `trace_*`；`rims_pid` → `trace_id`
- **接线**：`rims:load` 增加 `trace:load` + `trace:cfg`；`rims:tick` 增加 `trace:tick`（跨维度）；`pubb:tick` 相应移除

### 三、战桥接入（第二个使用方）

- **`bridge:trace_adapt/` 7 个函数** + **5 个成就**（`bridge:trace/{hurt,attack,cause_melee,cause_projectile,cause_fall}`）+ **2 个伤害类型标签**（`bridge:melee`、`bridge:fall`，远程用原版 `#minecraft:is_projectile`）
- **追踪名单**：`bridge:tick` 让 `trace_on` 跟着 `br_alive` 走；`stop_impl` 兜底摘标；**编号懒分配**
- **归因复用 `trace_win`**：不再自建「刚挨打」标签，直接找最近一个 `trace_win ≥ 1` 的人当受害者
- **一局一次清零**：`bridge:game/go` 调 `trace:reset`（进球复位不清，那是同一局）
- **修跨玩法串味**：`hook_float` 加维度守；`cfg` 改为每局开局由当前玩法重指（`pubb:game/{lobby,run}` / `bridge:game/go`）

### 四、实测中修掉的

第一轮进游戏后依次暴露、都已修：

1. **加载期两处函数整条作废**（游戏里只表现为“什么都没发生”）：
   - `trace:msg_kill` 第 4 行含 `$(pa)` 但**行首没有 `$`** → 选择器被当真解析。宏行在加载期不做参数解析，普通行会。
   - `trace:hit` 第 40 行 `execute if data <源> <路径> {nbt}` → **26.3 的 `if data` 只接受数据源 + 路径**，带 NBT 复合匹配直接报「错误的命令参数」。改用分数旗子 `#bypass`。
2. **淘汰公示不出**：`trace:kill` 用 `call_hook`（`$function $(f)`）调宏钩子，没带 `with storage` → 宏函数缺参整条失败。新增 `trace:call_hook_k`。
3. **近战被算成环境伤害**：`pubb:killfeed/assign` 的前置是「没有 `rims_pid` 才跑」，老存档里 `rims_pid` 早就有 → **`trace_id` 从来没被赋值（一直是 0）** → 归因上不了。`killfeed/tick` 补建 + `killfeed/attack` 改写 `trace_id`。
4. **`pubb:stats/attack_panel`** 的 `{"nbt":"atk.weapon"}` 没跟着命名空间改 → `ctx.weapon`。

### 五、观感调整

- **actionbar 只留一个百分比**：`命中 6.4 · 87%`、`受到 6.4 近战 · 87%`。原来那一长串拆解在实时对战里是噪音。分母 = 基础 + 武器自带（木剑 4.0），护甲 / 抗性 / 蓄力 / 虚弱压低它，力量 / 锭剑 / 燧石 / 暴击抬高它。
- **淘汰公示改成全称、零项省略**：不再出现「基 / 剑 / 锭 / 燧 / 力 / 余」「甲 / 韧 / 抗 / 吸」这类缩写；为零的加成项整条不写。
- **明细串在运行时拼**：`trace:parts_atk` / `parts_def` 把「全称 + 数值」拼成字符串数组（零项按分数跳过），再用 `{"nbt":…,"separator":"、"}` 渲染。这样「省略零项」不需要为每种组合各写一套模板。
- 面板（`/trigger trace_panel set 1/2`）同步改用同一份明细串。

### 六、收口调整

- **百分比一位小数 + 按方向着色**：`命中 6.4 · 87.5%`。同一行 3 条守卫（>100% 绿 / <100% 红 / =1000 灰），解析器只让最后命中的那条生效，不需要三套文件。
- **异色燧石改成乘算 +1%**（`add_multiplied_total`，原先是白值 +0.027）：29 层 = ×1.29，武器与锭剑的加成也一起吃这个倍率 —— 这才是「每携带 1 个，攻击伤害 +1%」该有的意思。
  - 施加：新增 `pubb:tint/apply_mult`（与 `tint/apply` 的白值分开），`tint/flint` 改用 `0.01 × 层数` + `add_multiplied_total`
  - 文本：`loot_table/tainted/flint.json` 的 lore 改为「攻击伤害 +1%（乘算，最多计入 29 个）」；`materials/*.json` 里嵌的同一段一并改；`opencase` 镜像同步（163 张表仍逐字节一致）；`RIMS_概率公示与异色表.md` 的燧石行与口径说明同步
  - 拆解：`trace/side_atk` 不再把燧石当白值相减 —— 「余」改成 `属性总量 − (基+剑+锭) × (1+燧‰/1000)`，燧石本身按百分比显示（`异色燧石 +29.0%（乘算）`）
  - 面板：`pubb:stats/attack_panel` 的燧石行改用百分比口径，末行改为「属性 =（基础 + 武器 + 锭剑）×（1 + 燧石%）；+ 力量 = 合计」

### 七、淘汰公示又加载失败（`separator`）

**`trace:msg_kill` / `trace:panel` / `trace:last` / `pubb:trace_adapt/kill` 四条一起在加载期作废**，日志：

```
Failed to load function trace:msg_kill
Can't parse function line 7: 'tellraw @a [{"text":"│ 防御：","color":"gray"},{"nbt":"k.defparts","storage":"trace:data","separator":"、","color":"#b8b8b8"}]'
```

- **原因**：26.3 的 `{"nbt":…,"storage":…,"separator":…}` 解析不过（`probe` 里那种不带 `separator` 的裸写法是好的）。这是本轮新引入的第三个加载期坑。
- **改法**：不用 `separator`。`parts_atk` / `parts_def` 追加的每一项自带前导「、」（`、韧性 2.0`），裸 `{"nbt":…,"storage":…}` 首尾相接正好拼成一句；护甲作为防御侧的第一项永远存在（裸身写 `护甲 0.0（减伤 0.0%）`），列表才有锚点。
- 三条加载期规则已全部写进 `docs/回归测试清单.md` 开头与 `docs/伤害追溯.md` 的「三个 26.3 坑」。

### 八、公示重排 · 附魔名 · 结算排行榜

- **淘汰公示**：交锋两行改成直接写「A 对 B / B 对 A」（不再用击方 / 受害方这种第三人称）；删掉「本局输出 / 承伤」那一行。
- **本局总数挪到结算**：新增 `pubb:rank/settle`，对局结束（`game/settle`）打印**输出前三 / 承伤前三**。名次用「比我高的人数」算，不需要排序算法；承伤含摔落、岩浆这类非玩家伤害。新增 objectives `rk` / `rk_i` / `rk_t`。
- **非玩家淘汰补数值**：`msg_env` / `msg_self` 改成读 `trace:data last`，补上「致死一击（抗性折算过才带『本应 … 的 X%』）」与「当时的防御」两行。
- **附魔名（方案 A）**：新增 `trace:enchant`，用 `SelectedItemSlot` + `Inventory[{Slot:Nb}]` 读主手的锋利 / 亡灵杀手 / 节肢杀手，按「、锋利 V」的形式追加到攻击侧明细串。**只报名字不折算数值** —— 附魔增伤不在 `attack_damage` 属性里，硬套公式会和版本脱节，数值仍落在「其他」残差。
- 环境伤害现在一律走 `env_calc`（没抗性时 raw = 实测、百分比 = 100.0%），死亡块才能统一分支；受击 actionbar 仍只在真有抗性折算时才显示百分比。

### 九、环境伤害分档（类别）

原来所有没有攻击者的伤害都挂一句「（环境伤害）」，太笼统。现在加一层**类别**，把 51 种具体原因归到 10 档：

| 类别 | 具体原因 |
|---|---|
| 近战 | 近战 / 怪物攻击 / 重锤 / 长矛 / 荆棘 / 蜂刺 |
| 弹射物 | 箭 / 三叉戟 / 火球 / 凋零之首 / 投掷物 / 末影珍珠 / 风弹 / 怪物投射物 / 唾液 / 音爆 |
| 爆炸 | 爆炸 / 重生点 / 烟花 |
| 摔落 | 摔落 / 撞墙 |
| 火焰 | 火焰 / 燃烧 / 岩浆 / 岩浆块 / 营火 / 硫磺方块 |
| 持续 | 饥饿 / 凋零 / 冻伤 / 龙息 |
| 窒息 | 溺水 / 脱水 / 窒息 |
| 虚空 / 边界 / 强制 | 虚空 / 世界边界 / 致命伤害 |
| 环境 | 仙人掌 / 甜浆果 / 铁砧 / 落石 / 钟乳石 / 石笋 / 挤压 / 魔法 / 闪电 / 未知 |

- 每个 `dmg_*.mcfunction` 末尾加一行 `data modify storage trace:data ctx.kind set value "<类别>"`（51 个）；桥的三个 `cause_*` 同样补上。
- `trace/meta` 把类别写进展示参数（缺省「未知」）；`hit` 读完就 `data remove` —— 这一击没有类别时不会沿用上一击的。
- 文案：受击行改成 `受到 4.0 弹射物（箭）`，有抗性折算时 `受到 4.0 弹射物（箭）· 80.0%`；死亡块 `死于 弹射物（箭）`、`因 持续（凋零） 误伤了自己`。

### 十、第四次加载期翻车：`No variables in macro`

淘汰面板又没出来（受击 actionbar 正常）。日志：

```
Failed to load function trace:panel / trace:last / trace:msg_kill / pubb:trace_adapt/kill / trace:enchant
Caused by: java.lang.IllegalArgumentException: No variables in macro
```

- **原因**：`$` 开头的行**必须至少含一个 `$(变量)`**。上一轮清 `separator` 时，把两条纯 `tellraw … {"nbt":…}` 行（防御那一行）留成了 `$` 前缀；`trace:enchant` 里 18 条「等级直接写在字面量里」的行也是纯字面量。这些行整条函数作废。
- **改法**：脚本全包扫一遍「`$` 开头但没有 `$(`」的行，去掉 `$` 前缀（共 22 条）。
- 规则「行内有 `$(变量)` ⇔ 行首有 `$`」现在是双向检查，写进了回归清单第 4 条与文档的「四个 26.3 坑」。

### 十一、公示数值两处错：nbt 列表不拼接、交锋数字小 10 倍

实测日志（`logs/latest.log` 的 `[CHAT]` 行）里抓到的原文：

```
│ 攻击：["基础 1.0"] → 有效 1.0
│ RyuTaki 对 RyuTak1：4.1（6 击）
│  #1 RyuTak1 47.5
```

- **`{"nbt":…}` 对列表不拼接**：它把 NBT 列表原样输出成 SNBT 文本（`["基础 1.0"]`），不是把元素当一个组件数组渲染。此前用 `separator` 想拼，26.3 又不认 `separator`。
  → **放弃 nbt 组件**：明细改成**每项一行**（`│ 　　木剑 3.0`），纯 `$(…)` 宏 + `execute if score` 守卫，零项不写。`parts_atk` / `parts_def` 删除。
- **交锋 / 本局数字小 10 倍**：`trace_out` / `trace_in` / `trace_oo` / `trace_oi` 存的是 ×100（百分之一颗心），但展示层一律按 ×1000 拆 i.t，于是同一份伤害在交锋里显示 4.1、在结算榜里显示 47.5。
  → `trace:kill` 与 `trace:panel_self` 里给这四个量补 `*= #c10`。
- 附魔名改为逐行显示：`trace:enchant` 去掉前导「、」并置 `#en1..3` 守卫分数，`meta` 把 `ctx.ench1..3` 抄进展示对象。
- **排查福利**：聊天框内容会以 `[System] [CHAT] …` 写进 `logs/latest.log`，以后出问题直接翻日志就行，不用截图。

### 审计修复（同版本内，来自 2026-12-15 审计报告）

`docs/审计报告_v0.8.0_2026-12-15.md` 报了 1 个 P1 + 2 个 P2，全部为真，已修：

- **P1 多人同 tick 上下文串位**：类别 / 原因 / 抗性穿透原来是全局 storage 与 fake-player 分数，而 `hit` 要下一 tick 才跑，两名玩家同 tick 受伤时后写覆盖先写。
  → 改为**受害者级分数** `trace_cause` / `trace_kind` / `trace_byp`；51 个 `dmg_*` 与战桥 3 个 `cause_*` 改写成写自己的分数；新增 `trace:cause_text`（52 条原因 + 11 类代码表）在结算前翻成文案；`flush` 用完清零。
- **P2 自制武器名从未生效**（我改燧石时重写 `side_atk` 漏掉的回归）：`cfg.hook_weapon` 只被写入、没被调用。已补回 `trace:call_hook` 调用。
- **P2 非玩家淘汰出现「本应 0.0 的 0.0%」**：`hit` 让环境伤害一律走 `env_calc`，连虚空 / 致命伤害也被套上抗性反推。
  → 默认「本应 = 实测、百分比 100.0%」，只有抗性真的生效（`#envr = 1`）才反推；死亡块随之走不带括号的分支。
- 文档补第三条边界：**护甲推演是参考值**（输入是属性攻击力，不是护甲前真实伤害）。
- **追加（实测抓到）**：多开复现时出现「死于窒息（摔落）」—— 类别与原因各走一条链路（两个分数、两张表），任一条滞后或写漏就会错配。改为**一个原因代码同时派生两个文案**（`cause_text` 里每个代码两行），`trace_kind` 只留给 `probe` 自查，展示不再读它；同时删掉 `hit` 里遗留的 `data remove ctx.kind`。
- **追加（同一轮实测发现）**：结算排行榜出现两个 `#1` —— 从没造成过伤害的人 `trace_out` 根本没有分数，`if score … <` 比较失败，名次停在 0 与第一名并列。改为排名前 `scoreboard players add @a trace_out/in 0` 先把 0 分建出来。

### 测试记录（12 / 12 通过，2026-12-15）

| # | 检查 | 结果 |
|---|---|---|
| 1 | 加载干净：无 `Failed to load function`，版本行正确 | ✅ |
| 2 | 受击 actionbar：一行、伤害 + 一位小数百分比 | ✅ |
| 3 | 百分比按方向着色（灰 / 红 / 绿） | ✅ |
| 4 | 淘汰公示逐行明细、零项不写、无方括号串 | ✅ |
| 5 | 交锋两行「A 对 B / B 对 A」、名字分色、数字与排行榜同量级 | ✅ |
| 6 | 附魔名出现在明细里（锋利 V 之类） | ✅ |
| 7 | 环境死亡块有「致死一击 + 防御」 | ✅ |
| 8 | 伤害分档：弹射物 / 爆炸 / 持续 / 火焰 … | ✅ |
| 9 | 结算排行榜：输出 / 承伤各前三，承伤含非玩家伤害 | ✅ |
| 10 | 异色燧石 ×1.29、面板 `29.0`、lore「+1%（乘算）」 | ✅ |
| 11 | `trace_panel` 两个面板与 `trace:probe` 的 id | ✅ |
| 12 | 战桥：近战 / 摔落 / 箭矢（弹射物）分档 | ✅ |

> 迭代期间踩到并修掉的加载期坑（`$` 前缀、`if data` 的 NBT 匹配、`separator`、`No variables in macro`）已写成常驻检查，见 `docs/回归测试清单.md` 开头。

### 许可变更（同版本内，不升号）

- 由「作者保留所有权利」改为 **RIMS Standard Restriction License 1.0（RSR-1.0）**：
  `LICENSE`（中文正文为准 + 英文对照）、`LICENSE-FAQ.md`（常见问题与申请模板）。
- **为什么不用现成许可**：先用 FCL-1.0-ALv2 试过一版，但 FCL 的 License Grant 明确允许再分发，与
  「未经许可不得再分发、不得独立上传」直接冲突；靠「附加条款」打补丁会留下「授权-限制」自相矛盾的坑。
  所以改为自定义许可：条款自洽，没有再分发授权，也没有需要声明优先级的冲突。
- 与 FCL 版相比放弃的两点：① 没有「满两年转 Apache-2.0」的自动开闸（改为「作者可就特定版本另行发布别的许可」）；
  ② 不再是公认许可，SPDX 记为 `LicenseRef-RSR-1.0`，平台显示为 “Other”。
- 明确写进来的三点边界：**自建服务器运营（含赞助）不算再分发**；**内容创作注明出处即可**；
  **整合包只能引用、不能附带文件**。
- `README.md` 徽章与许可段同步；打包分发时须一并附带 `LICENSE`（3.5 禁止移除许可文件）。
---

## 0.7.12 — 2026-12-15 · GPT 复核：PUBB 中途登记限维度；pack 格式 121.0；调试建场释放 forceload

- **PUBB 中途加入**：`game/flow` 的补登记用了无空间参数的 `@a`，主世界的新生存玩家也会被登记 `alive`（人在场外、计数在场上）。两条补登记现在都加 `at @s if dimension pubb:arena`：只登记 `pubb:arena` 内的生存/冒险玩家；观众在场地内切回生存仍照旧自动参赛。`join_match` 注释同步
- **pack.mcmeta**：按 26.3 的 `version.json`（data_major 121 / data_minor 0）改为 `min_format: [121, 0]` / `max_format: [121, 0]`，删掉旧的 `pack_format: 129` / `min_format: 107` / `max_format: 129`；README 兼容性说明同步
- **调试建场 forceload**：`bridge:debug/build_now`、`colorparty:debug/build_now` 结束时补 `forceload_off`（正常开局仍保留场地 forceload）
- **文档**：`docs/维度设计_2026-12-14.md` 的「第一阶段 / 第二阶段剩余 / 2D 部分完成」旧进度改为已收口，删掉过期等待区描述与 `ver0.7.2`；`docs/游戏流程与状态机.md` 中途加入写明「限 `pubb:arena`」并修正物资撒点中心；回归测试 #10 改为两个分支；bridge 函数计数 79→80

---

## 0.7.11 — 2026-12-15 · 复核 v0.7.10 审计报告：补上中途观战落点，整理文档

外部《RIMS_MCgameserver_v0.7.10_审计报告》的 B-1 / D-1 / D-2 / D-3 逐条核实成立，已修。

- **B-1** `bridge:tick` 的 `late_join=0` 观战路径原来只切旁观、没传送：新增 `bridge:player/to_spec`，切旁观并送到 `bridge:arena` 上空 `(0.5,140,0.5)` 的观战点、设场内重生点；`tick` 改调它（第一次「br_spec 且不是旁观」时触发一次）
- **D-1** `README_bridge_colorparty.md`：场地坐标改为维度内坐标；删掉 y=300 备份层；`bridge:debug/build` 改为「按 5 段模板重建并快照」，`colorparty:debug/build` 不再说快照；补上 `rims:tick` 分发说明
- **D-2** `docs/维度设计_2026-12-14.md`：三个维度「时间冻结」→「自然流逝」、`has_fixed_time: false`；战桥备份 z `200..256`→`200..312`；删掉已不存在的派对该备份行
- **D-3** `colorparty:help` 删掉重复的配置提示（保留带 `clump_start` 的那条）；`debug/build_now` 的完成提示与 `arena/gen_done` 的注释去掉「快照」字样

---

## 0.7.10 — 2026-12-14 · RIMS 全包审计：补回维度迁移漏掉的旧坐标 / 旧上下文

2026-12-14 全包静态审计（`docs/审计报告_RIMS数据包_2026-12-14.md`），基线 v0.7.9。修的都是 12-14 维度迁移的漏网项。

- `pubb:drop/scatter` 空投落点仍是旧地图 `-230..-10` → 改为 `-110..109`；兜底盒改 `x/z=-120,dx=240`，兜底落点 `0.5 300 0.5`
- `pubb:tracker`：`lodestone_tracker.target.dimension` 还写 `minecraft:overworld`（7 处 / 4 个函数）→ `pubb:arena`
- 空投箱：`loot/carepackage/place:4`、`loot/ensure_check:3-4` 的 `if block` 没带 `execute in pubb:arena run` → `cp_placed` 恒 0；8 秒兜底会把箱子重放一次
- `colorparty:arena/place_tile` 的宏 `fill` 补 `execute in colorparty:arena run` → `colorparty:debug/build` 不再把棋盘铺到主世界
- `pubb:load` 补建 `cp_scan` objective（`loot/carepackage/scan` 的 400 层保护原来失效）
- `game/lobby` 删掉指向不存在 objective 的 `kf_cause` 重置
- `game/stop` 补 3 条 `schedule clear`：`pubb:damage/clean`、`pubb:loot/carepackage/place_at`、`pubb:loot/glow_firework_repeat`
- 文档：新增全包审计报告；`final/*` 的过期权重注释、README / 名称空间结构里过期的函数计数一并更正

---

## 0.7.9 — 2026-12-14 · 色盲派对取消头顶的备份层

棋盘上方 100 格（y300）原来挂着一层 60×60 的 `clone` 快照，用来「回合结束后还原地板」。
从 0.7.5 起每回合都重新生成棋盘，快照已经没用了；而它是一整块悬在场地正上方的背板，**挡天光、拖光影性能**。

- 删除 `colorparty:arena/snapshot` 与 `colorparty:arena/restore` 两个函数
- `arena/gen_done` 不再拍快照；`stop_impl` 改为直接清空地板层
- `arena/build` 不再生成 y299–301 的 barrier 壳；清空范围仍到 y301，所以**老存档里残留的旧背板会在下次建场时被扫掉**

---


## 0.7.8 — 2026-12-14 · 保留一份 `opencase:` 战利品表，适配旧地图结构

PUBB 的地图结构是从主世界整块搬来的，里面的箱子写的是旧命名空间 id（`opencase:rich/p8` 这一类）。
重构把战利品表统一挪到 `pubb:` 之后，旧 id 变悬空 → 箱子打开是空的，而且**不报错**，只能靠肉眼发现。

- 把 `data/pubb/loot_table/` 整份镜像到 `data/opencase/loot_table/`（163 张，逐字节一致）
- `opencase:` 定为**只读兼容别名**：要改只改 `pubb:`，再 `robocopy /MIR` 重新镜像；新代码一律用 `pubb:`
- 文档：名称空间结构新增「兼容别名」一节；README 目录树补一行

---


## 0.7.7 — 2026-12-14 · 修 colorparty 生成函数语法错误（场地铺不出来）

0.7.5 重写 `arena/gen_one` 时，32 条计数行写成了：

```
scoreboard players operation #c1 cp_count += #area
```

`scoreboard players operation` 的源分数必须带 objective，少了 `cp_tmp`。
结果整条 `colorparty:arena/gen_one` 解析失败（日志：`Failed to load function colorparty:arena/gen_one`，`line 83 ... t += #area`），
生成循环每 tick 调一个不存在的函数 → 棋盘一格都铺不出来。

已改为 `+= #area cp_tmp`，并全包扫过：`operation` 源缺 objective 的行现在为 0。

---


## 0.7.6 — 2026-12-14 · PUBB：修复撤离失效、观战坠落、无限系列给不出方块

### 结束后回城失效（根因：`if dimension` 判的是命令来源的维度）

`rims:dim/evacuate` 原来写的是 `execute as @a if dimension pubb:arena run ...`。
但 `settle` 是 `schedule` 调起来的，**命令来源在主世界**，`if dimension` 判的正是来源维度，于是条件恒假、一个人都撤不回来。
日志里 22:25:59「已归位」之后 22:26:02 / 22:26:07 仍在「掉出了这个世界」就是证据。

修法：`execute as @a at @s if dimension ...`——先用 `at @s` 把来源挪到玩家本体，再判维度。
`rims:dim/where` 一并加上 `at @s`。

### 观战把人钉在死亡处

`game/eliminate` 原来把重生点钉在死亡坐标，死于虚空时会在虚空里反复复活再坠落。
现在切成旁观后统一送到地图上空看台 `(-0.5, 170, -0.5)`（俯角 45°），重生点也设在那里。

### 无限系列给不出方块

`infinite/block_loot_give`、`block_loot_main`、`block_loot_off` 里的战利品表 id 多写了一层前缀：
`pubb:loot_table/artifact/infinite/b$(code)` → 实际文件在 `data/pubb/loot_table/artifact/infinite/b1.json`，
正确的 id 是 `pubb:artifact/infinite/b$(code)`。三个文件已改，36 张表（b1..b36）都在。

---


## 0.7.5 — 2026-12-14 · 色盲派对：32 类方块、每回合重铺、色块逐回合变小

### 棋盘：16 色 × 混凝土 / 陶瓦 = 32 类，互不混淆

- 每块地砖现在是一个**具体方块**：`minecraft:<color>_concrete`（编号 1..16）或 `minecraft:<color>_terracotta`（17..32）
- 方块标签从 16 个短名（`white` …）拆成 32 个（`white_concrete` / `white_terracotta` …），一类一个标签，判定按方块走
- 目标播报会写明材质：`白色混凝土` / `白色陶瓦`，同时给出对应方块到 hotbar 第 4 格当参照
- 陶瓦不再被当成「混凝土同色」，两边同时出现在场上，但规则上互不相干

### 每回合重铺棋盘

- `round/resolve` 不再从备份克隆还原，改为 `round/next` → `arena/regen` 重铺
- 生成流程：清空 y200 层 → 按回合算色块边长 → 逐块随机颜色 → 铺满；生成完由 `arena/gen_done` 直接进 `round/start`
- 备份壳（y299–301 的 barrier）保留，`stop` 时仍可 `arena/restore` 收尾

### 色块逐回合变小

| 回合 | 色块边长 | 一块占几格 | 总块数 |
|---|---|---|---|
| 1 | 4 | 4×4 = 16 格 | 25 |
| 2 | 3 | 3×3 = 9 格 | 49 |
| 3 | 2 | 2×2 = 4 格 | 100 |
| 4+ | 1 | 1 格 | 400 |

- 新配置 `clump_start`（默认 4）：首回合色块边长，之后每回合 -1，最小 1；想更碎就调小
- 边缘的块会自动收窄，不会越界

### 其它

- `ui/update` 建造进度条按实际块数（`#n_chunks`）显示，不再是固定 400
- `help` 补充规则与 `clump_start` 配置项
- 上一版（0.7.4）的掉落缓冲 `fall_buffer` 保留

---


## 0.7.4 — 2026-12-14 · 色盲派对：地板只用混凝土 + 淘汰加掉落缓冲

### 地板材质（混凝土是混凝土，陶瓦是陶瓦）

原来每块砖会随机选 `X_concrete` 或 `X_terracotta`，而颜色标签把两者算作同一个颜色。
陶瓦的同名颜色观感差得远（浅灰陶瓦偏米、白陶瓦偏粉、黄陶瓦偏土），于是会出现「看着是橙色、判定算白色」的不公平淘汰。

- `arena/gen_one`：去掉陶瓦分支，16 色只用 `minecraft:<color>_concrete`
- `tags/block/*.json`：16 个颜色标签各自只保留对应的混凝土

黑白灰系尤其明显：`white_terracotta` 与 `white_concrete` 在屏幕上是两种颜色，但规则里是同一个「白色」。

### 淘汰的掉落缓冲

原来判定是 `cp_y <= 200`（地板高度），砖一塌、脚下空一格就立刻出局，看不到下落过程。

- 新增配置项 `fall_buffer`（默认 **3 格**）：淘汰线 = `地板 y − fall_buffer`，即脚落到 y≤197 才判出局
- `round/tick`（对局中）与 `round/fall_tick`（塌陷结算窗口）都改用这条线
- 想更硬核就调小（0 = 立刻出局），想更宽容就调大

---


## 0.7.3 — 2026-12-14 · 新增只读探针命名空间 `probe:`

排障用的独立命名空间，8 个函数，全部只读：不出货、不改状态、不挂 tick 链。

| 命令 | 看什么 |
|---|---|
| `/function probe:help` | 可点击的索引 |
| `/function probe:all` | 环境 + 三玩法 + 异常自检 |
| `/function probe:env` | 三维度是否在位（y−64 基岩 / y64 水面）、边界直径、调用者所在维度 |
| `/function probe:pubb` | state / 参赛 / 建图令牌与 25 格计数 / 五阶段计时 / 空投 / 物资 / 圈心标记 |
| `/function probe:bridge` | state / `#ready` / 比分与目标 / timer / 两桥段与备份区是否在位 |
| `/function probe:colorparty` | state / 轮次 / 存活与登记 / 棋盘是否在位 |
| `/function probe:anomaly` | 只报异常：对局中缺圈心、物资 0 点、战桥 `#ready=0`、派对棋盘缺失、两玩法同时运行 |

设计取舍：**不读 bossbar**（`bossbar get` 在本版本不可靠），改为读驱动它的那几个 `phase*_time` 分数；维度是否存在用「y−64 是不是基岩」这种不会误报的方块检查，而不是试传送或试召唤。

---


## 0.7.2 — 2026-12-14 · 三个玩法迁入自定义维度，三局整局验收通过

### 新特性

| 玩法 | 场地维度 | 说明 |
|---|---|---|
| PUBB | `pubb:arena` | 基岩 −64 + 128 层水（水面 y64）；240×240 网格由 31 个地形模板现场生成 |
| 战桥 | `bridge:arena` | 同款水面地形；5 段结构模板 `place template` 拼接 113 格 |
| 色盲派对 | `colorparty:arena` | 同款水面地形；60×60 棋盘 `fill` 生成于 y200 |

三个玩法共用一条出入口契约：主世界 `-361 92 -307` 等待 → 各自维度入场 → 结束时 `rims:dim/evacuate` 送回主世界（位置与重生点一起复位）。入场时机分别是 `pubb:drop/launch`（起跳那一 tick）、`bridge:game/go`（倒计时归零）、`colorparty:game/to_countdown`（倒计时开始），不再「启动即入场」。

### 修复

- **PUBB 无法开局**：包装脚本把一条中文注释包成了 `execute in ... run # ...`，整条 `pubb:zone/start/begin` 解析失败。
- **战桥 debug 函数加载失败**：文件带 UTF-8 BOM，第 1 行不再是注释。
- **bossbar 进度条全部停在满格**：`zone/tick` 以圈心标记为闸门，而标记被召唤到场地外未加载区块；改为按 `state 3..7` 驱动。
- **物资只撒出 10/80**：`loot/summon_point` 用圈心标记当锚点，同一原因；改为固定坐标。
- **战桥场地被抹平**：`#ready` 卡在 1 导致跳过重建、用空备份 `restore`；`bridge:load` 每次 reload 复位。
- **桥贴在水平面上**：三段桥按 y64 放，实测桥体在 y 80..83；改为 y80。
- **结束回主世界后死亡会重生回空场地**：`spawnpoint` 在场地维度里设置；改为在 overworld 设置，并补 `rims:dim/evacuate` 兜底。
- **色盲派对边界被写到主世界**：`colorparty:game/prepare` 的两条 `worldborder` 没包维度。

### 清理

- 移除 10 条 `[dbg]` 调试播报（`pubb:lobby_go`、`pubb:zone/setup`、`pubb:zone/start/begin`、`pubb:loot/*`）。
- 色盲派对去掉自带的等待台（y216）与观战台（y220），入场直接落到棋盘中央。
- 战桥 `arena/build` 改为按 5 段模板重建，备份区从 `z -262..-150` 移到 `z 200..312`。
- 版本播报与 `pack.mcmeta` 更新到 `v0.7.2`，署名改为「由凌泷泷和 dsh 提供技术支持和更新」。

### 兼容性

仅 **Minecraft 26.3** 实测。26.0~26.2 / 26.4 未验证：`dimension_type` 的 `attributes` / `default_clock` / `timelines` 与 `world_clock` 注册表是 26.3 的写法，旧版本若不认这些字段会导致整包加载失败。

---


## 0.7.0 — 2026-12-14 · 名称空间重构（rims 拆成 pubb / bridge / colorparty / rims）

**动机**：`rims:` 里塞了 547 个函数，大逃杀本体、物品系统、地图刷新混在一起；`pubb:` 是个只有 4 个小结构的空壳；`opencase:`（空投箱/物资）、`zonez:`（缩圈）和 `rims:` 互相反调。

**结果**

| 命名空间 | 前 | 后 |
|---|---|---|
| `pubb` | 0 函数 / 4 结构 | 638 函数 / 31 结构 / 163 战利品表 / 77 advancement |
| `rims` | 547 函数 | 8 函数（load、tick、util×4、debug×2）+ 冻结注册表 |
| `opencase` | 68 函数 / 147 战利品表 | 并入 `pubb:loot/*`、`pubb:loot_table/*` |
| `zonez` | 31 函数 | 并入 `pubb:zone/*` |
| `bridge` / `colorparty` | 78 / 54 | 不动 |

**地图刷新**：31 个地形模块从 `data/minecraft/structure/` 迁到 `data/pubb/structure/`，模板 id `minecraft:<name>` → `pubb:<name>`。取存档 `generated/` 的新版（9 个模块数据包里的副本停在 7-23，存档 12-06～12-13 重存过）。旧副本整体移入 `_legacy/minecraft_structure/`。

**函数**：`rims:bomb_*`→`pubb:bomb/*`、`rims:final_*`→`pubb:final/*`、`rims:death_*`→`pubb:death/*`、`zonez:zXxx`→`pubb:zone/xxx`（去 z 前缀）、`opencase:*`→`pubb:loot/*`。`rims:load` 94 行单体初始化拆成 `rims:load`（公共 + 播报 + 分发）与 `pubb:load`（对局初始化）。

**冻结**：附魔（`rims:artifact` 等 4 个）、物品修饰符（2）、唱片（1）与相关标签**故意不改名**——这些 id 存在玩家背包的物品组件里，改了旧物品会静默失效。计分板 objectives（52 个）与物品 `custom_data` 标记同理，全部不动。

**归档**：`_legacy/` 下收 37 个旧结构副本、13 个 rims 结构、2 个孤儿 template_pool、存档里未注册的 `ryuyu.nbt`（等待处备份）。删除空命名空间 `opencase`/`zonez`/`shop`/`teamsystem`。

**验证**：780 个函数 id、165 张战利品表、77 个 advancement、31 个结构的引用闭合检查 0 悬空；全部 json 可解析。详见 [名称空间重构](名称空间重构_2026-12-14.md)。

**破坏性**：`/function rims:game/run` 这类旧写法失效，入口换成 `pubb:`；对照表见 [名称空间结构](名称空间结构.md)。

---

## 未发布 — 2026-12-13 · 可投掷火焰弹威力 4 → 3，并核对「同款方向问题」

- `item/throwable_fire_charge/player/trigger/consumed`：`ExplosionPower` / `explosion_power` 由 **4 → 3**（原版火焰弹为 1）。
- 同款问题核对（对照上一轮 RPG 的那几个坑）：
  - **方向**：没有同样的错。它走公共工具 `rims:util/get_direction_vector`，两端都以**脚下**为基准（`@s.Pos` 与 `positioned ^ ^ ^1` 的差），不依赖 1.62 视高，潜行/爬行/缩放都不影响；
  - **`var` 计分板**：`get_direction_vector` 第一行就 `objectives add var`，新世界也不会算出零向量；
  - **残留标记**：`get_direction_vector/2` 用的是刚召唤的 `@s`（不是 `sort=nearest`），末尾 `kill @s`，不会被旧标记带偏；
  - **NBT 键名**：`fireball` = `LargeFireball`，26.3 仍然是 `ExplosionPower`（camelCase，反编译确认）；`Owner` 也仍是 `Projectile` 的存盘键（反编译确认），两个都写对了。
- 唯一与 RPG 不同的地方（不是错）：生成点用的是「脚下 + 视线前方 1 格」（共用 `shoot_in_direction` 的既有行为），比准星低约 1.62 格；
  低头对着脚边扔时 `^ ^ ^1` 可能落在实心方块里，会立刻引爆自伤。要改成「眼前出膛」，得把「算方向」和「定生成点」拆开（不能直接给调用加 `anchored eyes`，否则差值会多出 1.62，反而复现 RPG 的老 bug）。

---
## 未发布 — 2026-12-13 · 修：铁拳火箭筒初始方向（视高假设 + var 板）

**查出来的问题**（`item/firework_crossbow/rpg_aim.mcfunction`）：

1. 方向基准用了「脚下 + `1620`（1.62 视高）」去减「眼睛 + 视线 1 格」。只有**站直**时两者才对得上；
   潜行（视高 1.27）、爬行（0.4）、以及 `gnome`/蘑菇缩小（scale）时，算出的方向会整体向下偏 (1.62 − 实际视高) 每格，
   —— 潜行开火约 19° 偏下，爬行约 50°，火箭直接往地上扎。
2. `rpg_aim` 自己没有建 `var` 计分板；全靠 `rims:util/get_direction_vector` 顺手 `objectives add`。
   在从未用过风弹/投射物工具的新世界里，`store result score … var` 全部失败 → 方向变成 `(0,0,0)`，火箭原地垂直掉落。
3. 取样标记 `rpg_tip` 只在使用后 kill；若上一次中途出错留下旧标记，`sort=nearest` 可能读到旧点 → 方向乱。

**改法**：两端都以**脚下**为基准（`@s` 的 `Pos` 与 `positioned ^ ^ ^1`，不含视高，姿势/缩放都不影响方向）；
函数开头先 `scoreboard objectives add var dummy Var` 并 `kill @e[tag=rpg_tip]` 清残留。
初速仍为 `单位向量 ×2`（2 格/tick），火球生成点仍是「眼睛前方 1 格」，未改。

**另记**：`rpg_launch` 里 `data modify … nbt.power` 赋的是旧版列表字段；26.3 的 `AbstractHurtingProjectile` 用的是标量 `acceleration_power`（反编译可见 NBT 键），
所以这行现在是死代码 —— 既不参与方向也不参与初速。未擅自改成 `acceleration_power`（那会改变飞行加速度），需要的话另开一条。

---
## 未发布 — 2026-12-13 · 战桥删掉风弹；全程抗性 III → I

### 风弹整套移除

| 文件 | 改动 |
|---|---|
| `kit/red`、`kit/blue` | 删掉 `give @s minecraft:wind_charge 1` 与 `br_winds` / `br_wind` 的初始化 |
| `game/play_tick` | 删掉 `bridge:kit/wind_tick` 的每 tick 调用 |
| `kit/wind_tick`、`kit/wind_cd` | **删除**（风弹的偏差阶梯恢复） |
| `load` | 删掉 `br_wind` / `br_winds` / `br_winds_last` 三个计分板定义 |
| `player/to_red`、`to_blue`、`to_lobby` | 删掉对应 `set` / `reset`（计分板已不存在，留着会每 tick 报错） |
| `config/init` | 删掉 `wind_max` / `wind_base` / `wind_step` / `wind_min` 四项默认值 |
| `help`、`README` | 同步删掉风弹相关说明 |

补箭（`arrow_tick` / `arrow_cd`）不受影响，仍是「目标 3 支、满额 15 秒、每差 1 支 -2 秒」。

### 全程抗性

- `player/match_buffs`：`effect give @s minecraft:resistance infinite 2 true` → `… infinite 0 true`，即**抗性提升 I**（amplifier 从 0 起算）。
- `player/respawn_done`：删掉 3 秒的 `resistance 3 1`（Resistance II）。理由：同一条效果只有一份，II 会把全程的 I 顶掉，3 秒到期后整条消失 —— 变成「复活后反而没有任何抗性」。出生保护只保留 3 秒**抗火**，actionbar 文案同步改成「3 秒抗火」。
- 调用点仍是 `player/refresh`（开局 / 进球复位）与 `player/respawn_done`（复活），持续到比赛结束；`to_lobby` 的 `effect clear` 会摘掉。
## 未发布 — 2026-12-13 · 战桥分队恢复「随机」

**问题**：上一轮把「随机 50/50 + balance」换成「补进人少的那队」时，遍历用的是 `@a` 的固定顺序，于是分队其实变成了确定的——两人开局永远「第一个进服的去红队」，看起来像随机坏了。

- `game/split`：第 2 遍不再直接 `as @a[...] run split_one`，改为先给没队标的人打 `br_need`，再交给 `game/split_pick`。
- `game/split_pick` **新增**：每轮 `as @a[tag=br_need,limit=1,sort=random] run bridge:game/split_one`，处理完递归下一轮，直到没人带 `br_need`（一次开局最多递归 64 层）。
- `game/split_one`：只负责「把手上这个人补进人少的那队」并摘掉 `br_need`；人数均衡仍由 `#r/#b` 实时累加保证。
- `stop_impl` 顺手清 `br_need`，防止上一局的临时标记残留。
- 结果：**谁去哪队是随机的**，而「两边人数差 ≤ 1 / 永不 0:N」的性质不变（2 人随机 1v1、5 人随机 3v2）。

## 未发布 — 2026-12-13 · 战桥：全程抗性提升 III（持续到比赛结束）

- 新增 `bridge:player/match_buffs`：`effect give @s minecraft:resistance infinite 2 true`（III = amplifier 2，`infinite` = 持续到比赛结束）。
- 挂载点：
  - `player/refresh` 末尾 —— 入场（`to_red`/`to_blue`）、每次进球复位（`round/reset`）都会走到；
  - `player/respawn_done` 末尾 —— 复活后再贴一次（死亡会清空药水效果；且排在 3 秒出生保护之后，不会被较弱的 Resistance II 盖掉）。
- 结束即失效：`stop_impl` → `player/to_lobby` 里的 `effect clear @s` 会一并摘掉；中途被淘汰送大厅时同理。
- 原有的 3 秒出生保护（Resistance II）保留但已被 III 覆盖，`respawn_done` 的动作栏文案未改。

---
## 未发布 — 2026-12-13 · 战桥：队友之间关掉碰撞

`bridge/function/game/start_build` 里两支队伍的 `collisionRule` 由 `pushOtherTeams` 改为 **`pushOwnTeam`**。

- 26.3 的实际判定（反编译 `EntitySelector.pushableBy`，`Level.getPushableEntities` 用它筛可推挤对象）：
  - `PUSH_OWN_TEAM` + `isAlliedTo` → 不推 → **同队之间可以穿身而过**；
  - `PUSH_OTHER_TEAMS` + 非同队 → 不推 → 只跟队友互挤。
  所以原来的 `pushOtherTeams` 恰好把队友留在碰撞里，这就是「队友互相顶」的根因。
- 现在：队友之间不互推；**不同队之间照旧互挤**（保留卡位）。`gamerule pvp true`、`friendlyFire false` 不变。
- 只动 `bridge_red` / `bridge_blue`，`rims` / `colorparty` 的队伍未改。

---
## 未发布 — 2026-12-13 · 铁壁（Bulwark）抗击退抗性 → +100

| 文件 | 位置 | 旧值 | 新值 |
|---|---|---|---|
| `artifact/showcase/bulwark.json` | `bulwark_kb`（`minecraft:knockback_resistance`） | 1 | **100** |
| `pubb:legacy`（空投 care_package 用）里的同名铁壁 | `bulwark_kb` | 0.3 | **100** |

- 两条都只改抗击退抗性，护甲/韧性/词条文本未动。
- `minecraft:knockback_resistance` 原版上限 1.0（=100%），所以 100 在结算时仍夹到满抗性；`pubb:stats` 面板用 `attribute … get 100` 读数，会显示 **100**。

---
## 未发布 — 2026-12-13 · Y 微调（volcano +2）

| 模块 | 旧 y | 新 y | 说明 |
|---|---|---|---|
| `volcano` | 100 | **102** | 山脚层抬高 2 格 |

- 权重未动，总权重仍 **2477**。

---
## 未发布 — 2026-12-13 · Y 微调（mangrove 组 −5）

| 模块 | 旧 y | 新 y | 说明 |
|---|---|---|---|
| `mangrovelt` / `mangrovert` | 79 | **74** | 整体偏高，整组降 5 格（两块统一，零公差可拼） |

- 权重未动，总权重仍 **2477**；`y` 范围仍是 **68–104**。
- 地基由 `mapgen/fill_module` 按 `base` 自动填到 `base-1`，降低 y 不会留空腔。

---
## 未发布 — 2026-12-13 · 修：铁拳火箭筒开火会把另一只手的物品一起清掉

**问题**：`item/firework_crossbow/rpg_fire_main` 与 `rpg_fire_off` 里各有两行 `item replace`（一行清主手、一行清副手），
不管火箭筒拿在哪只手，**两只手都会被换成空气** —— 双持时另一只手的物品（包括神器）直接消失。

**改法**：

- `rpg_fire_main`：发射后只清 `weapon.mainhand`，并先 `if items` 确认主手仍是铁拳；
- `rpg_fire_off`：发射后只清 `weapon.offhand`，同样先确认；
- 另一只手的物品原样保留。双持两把铁拳时各自打一发、各消耗一支（与原设计一致）。

调用方 `player/trigger/shot`、`game/flow` 本来就是主/副手两条独立分支，未改动。

---
## 未发布 — 2026-12-13 · Y 微调（swamp 组 +1 / iceground +2）

按实测接边效果调整两个模块的底面 `y`（`data/rims/function/mapgen/modules.mcfunction`）：

| 模块 | 旧 y | 新 y | 说明 |
|---|---|---|---|
| `swampld` / `swamprd` / `swamplu` / `swampru` | 69 | **70** | 水面比邻居低 1 格，整组抬 1 格（组内仍统一，零公差可拼） |
| `iceground` | 84 | **86** | 地面偏低，抬 2 格 |

- 权重未动，总权重仍 **2477**；`y` 范围仍为 **68–104**。
- 地基由 `mapgen/fill_module` 按 `base` 自动填到 `base-1`，抬 y 只是地基变高，不用补方块。
- 室内固定点（`mapgen/indoor/*`）是相对模块原点写的，抬 y 不用重做。

---
## 未发布 — 2026-12-13 · 战桥复位补清 y 98 以上的方块

**问题**：`arena/restore` 只 `clone` 备份区（`y 64..98`），玩家在场地顶上（`y ≥ 99`）堆出来的方块既不在备份里、也不会被覆盖，于是每回合都留着。

- `data/bridge/function/arena/restore.mcfunction`：`clone` 之后补 3 条 `fill … air`，清 `y 99..119`（每层 37×113 = 4181 格，7 层一条 = 29267 格，`fill` 上限 32768 格，拆成 99..105 / 106..112 / 113..119）。
- 同文件清理盒从 `dy=38`（y 63..101）扩到 `dy=56`（y 63..119），顶上塔上的人、射上去的箭、掉落物一起收掉。
- 备份区（`arena/snapshot`）不动，仍是 `64..98`；想清更高照注释每 7 层加一条即可。
## 未发布 — 2026-12-13 · 补箭 / 补风弹改为「偏差阶梯，15 秒基准」

**规则**：以目标数量为满档，`冷却 = base − (目标 − 现有) × step`，夹到 min。

| 补给 | 目标 | 满额 | 每差 1 个 | 实际阶梯 |
|---|---|---|---|---|
| 箭 | `arrow_max` 3 | `arrow_base` 300t（15 秒） | `arrow_step` 40t（2 秒） | 3 支 15s / 2 支 13s / 1 支 11s / 0 支 9s |
| 风弹 | `wind_max` 1 | `wind_base` 300t（15 秒） | `wind_step` 40t（2 秒） | 1 个 15s（不补） / 0 个 13s |

- 新增 `bridge:kit/arrow_cd`、`bridge:kit/wind_cd` 两个只负责算冷却的小函数；`arrow_tick` / `wind_tick` 变成「数数量 → 变化就重算 → 倒数 → 零点补 1」。
- **数量一变就重算**（`br_arrows_last` / `br_winds_last` 记上一次的数量）：射空后立刻按 9 秒倒数，而不是把满额那个 15 秒走完 —— 这是本次唯一的行为差异点。
- 补给前的零点分支会先填一次冷却，背包满导致物品掉地上时不会每 tick 刷一支。
- `kit/cap_arrows` 删除：超额箭不再「全清再发 3 支」，改为每 tick 收走 1 支直到 `arrow_max`，这样改 `arrow_max` 不用改文件。
- 配置项：`arrow_base` 70→300、新增 `arrow_max`(3) / `wind_base`(300) / `wind_step`(40) / `wind_min`(20)；`wind_regen` 作废。

## 未发布 — 2026-12-13 · 战桥抬头改 actionbar；RIMS 移植「创造 / 旁观 = 观众」

### 战桥：所有 title 改走 actionbar

- 14 个文件、20 处 `title … title` / `title … subtitle` 全部改成 `title … actionbar`：大标题与副标题合成一行（`主体 · 说明`，中间 ` · ` 用 dark_gray）。
- 同一处原先是「先 subtitle 再 title」的两条，现在是一条；原先按队伍分发的三条（全场 / 红队 / 蓝队）仍是三条，靠后执行的覆盖前面的，语义不变。
- 涉及：`game/{prepare,start_build,countdown_tick,go,draw,overtime,win_red,win_blue,countdown_tick}`、`round/{reset,score_red,score_blue}`、`player/{on_death,fall_out,respawn_done}`。

### RIMS：创造 / 旁观按观众处理（照抄战桥的判定）

| 文件 | 改动 |
|---|---|
| `zonez/zstart/begin` | 只把「冒险」转生存（`gamemode survival @a[gamemode=adventure]`），再 `tag @a remove alive` + `tag @a[gamemode=survival] add alive` 定参赛名单；清包 / 末影箱 / 成就 / 弹药 / 效果 / 经验 / 50 血 / 缩放到 `@a[tag=alive]`；地面撒点同；新增观众提示与「一个参赛者都没有」警告 |
| `rims/game/lobby` | 清包拆成 `pubb:game/lobby_clear`，只对生存/冒险调用；`gamemode adventure @a` → `@a[gamemode=survival]` |
| `rims/game/flow` | 中途加入改为 survival / adventure 两遍筛选 → `pubb:game/join_match`；建图期只把生存转冒险 |
| `rims/game/join_match` | **新增**：`#match_players += 1` + 提示 + `tag @s add alive` |
| `rims/game/lobby_clear` | **新增**：清一名玩家的背包 / 鞘翅 / 末影箱 / 药水 |
| `rims/game/kit` | 只发给 `@a[tag=alive]` |
| `rims/drop/launch` | 起飞前清包 / 发鞘翅 / 饱和全部只对 `tag=alive` |
| `rims/drop/end` | 清饱和只对 `tag=alive` |

效果：创造模式管理员不再被 `gamemode survival @a` 拽进对局、不再被清背包、不进空投、不计入胜负人数；中途切回生存会自动补登记。文档同步到 `docs/游戏流程与状态机.md` 的「关键守卫」。
## 未发布 — 2026-12-13 · 战桥 kit 与复位状态调整

| 项 | 旧 | 新 |
|---|---|---|
| 皮革甲 | 无色（原色棕） | 按队伍染色：红 `#FF2D00`（`dyed_color=16723200`）、蓝 `#00E5FF`（`dyed_color=58879`），头胸腿脚整套 |
| 金苹果 | 8 | **1** |
| 雪球 | 16（击退效果已被取消） | 改为 **4 个风弹**（`minecraft:wind_charge`） |
| 面包 | 无 | **4** |
| 木剑击退 | 击退 I | **击退 II**（`bridge:kit/sword` 的 `minecraft:knockback` 1 → 2） |
| 弓 | 白板弓 | **冲击 I**（新增 `bridge:kit/bow` 战利品表，`minecraft:punch` 1，与木剑同一种 `set_enchantments` 写法） |
| 补箭 | 固定 `arrow_regen` 70t（3.5 秒）补 1 支 | **阶梯式**：`arrow_base 100t`（5 秒）起步，背包里每多 1 支箭减 `arrow_step 20t`（1 秒），下限 `arrow_min 20t`；0/1/2/3 支分别 5/4/3/2 秒 |
| 风弹 | 4 个，无恢复 | **1 个**，用掉后每 `wind_regen`（100t = 5 秒）自然回 1 个，上限 `wind_max`（默认 1） |
| 复位状态 | 只重发 kit，血量 / 饱食度保留 | 新增 `player/refresh`：进球复位、开局出生、复活都清效果 + 补满血量与饱食度 |

- `player/refresh.mcfunction` **新增**：`effect clear` + `instant_health`（振幅 4）+ `saturation`（振幅 19，等价 `eat(20, 1.0)`）；调用点 `round/reset`、`player/to_red|to_blue`、`player/respawn_done`。
- `respawn_done` 里 refresh 放在出生保护之前，避免 `effect clear` 把刚给的 Resistance 清掉。
- 风弹恢复 **新增** [kit/wind_tick](<data/bridge/function/kit/wind_tick.mcfunction>)：`clear … 0` 数数量，满额时计时停在 0；新增计分板 `br_wind`（计时）/ `br_winds`（数量），由 `game/play_tick` 每 tick 对 `br_alive` 调用。
- 补箭重写 [kit/arrow_tick](<data/bridge/function/kit/arrow_tick.mcfunction>)：`br_arrow = arrow_base - br_arrows × arrow_step`，再夹到 `arrow_min`；`arrow_regen` 这一项作废（旧世界里的残留分数不读取）。
- 出生 / 复活 / 发 kit 时 `br_arrow` 置 0，由下一 tick 按当时箭数定档；`kit/cap_arrows` 压回 3 支时同步写回 `br_arrows`，避免那一 tick 用旧箭数算冷却。
- 染色组件写法：26.3 的 `minecraft:dyed_color` 走 `ExtraCodecs.RGB_COLOR_CODEC`（整数或 `#RRGGBB` 都吃），这里用整数避免引号转义。

## 未发布 — 2026-12-13 · 修复：地面物资一个都不刷（撒点命令语法错）

**现象**：上一版改完之后开局一个物资箱都没有，聊天栏也没有 `[dbg] 物资点位复核完成`。

**定位**（从存档里的 `data/minecraft/scoreboard.dat` / `data/opencase/command_storage.dat` 反推，不靠猜）：

- `#r2=13456`、`#lr=-47`、`#lz=-94`、`#la=11045`、`#lx=-167` 都在 → 随机撒点 + 圆内判定**是正常的**；
- `loot.args={x:-167,z:-214}` 已写进 storage → 宏**确实被调用了**；
- `#glow_on=1`、`#loot_indoor_n=61` → `spread` / `scan_start` / `place_all` 都跑到了；
- 但地面点位 0 个（`#lscan_ok` 根本没建出来，0 分不入档）→ **`scatter_one` 里那条宏命令每次都失败**。

根因：26.3 的 `execute positioned over <heightmap>` **不带坐标参数**（反编译 `ExecuteCommand.register` 可证：`over` 只有 `heightmap` 一个子参数，它的 redirect 修饰符读的是**当前执行位置的 x/z**）。
我却写成了 `positioned over world_surface ~ ~ ~`，多出来的 `~ ~ ~` 让整条命令解析失败 → 一个标记都没召唤出来。

**改法**（顺手把这套写法彻底换成包里已验证过的原语，不再依赖 heightmap）：

- `loot/summon_point`：圆内判定后，先在圈心 `summon` 一个 `loot_new` 标记（旧写法），再把坐标写进 storage 调宏。
- `loot/scatter_one`：`$tp @e[type=armor_stand,tag=loot_new,limit=1,sort=nearest] $(x) 320 $(z)`（与 `pubb:loot/snap_to_ground` 同一写法），然后调 `loot/sink`，最后把标记转正成 `loot_point`。
- 新增 `loot/sink`：从 y=320 往下沉，**脚下不是空气就停** —— 水面、半砖、台阶、栅栏、花草、雪层、藤蔓、睡莲、树叶都算地表；400 层保护（与 `pubb:loot/carepackage/scan` 同一套递归写法）。
- `loot/spread`：新增 `[dbg] 撒点完成：地面点位 N 个` 一行，N=0 就说明链路又断了，下次一眼能看出来。
- `loot/spawn` / `loot/clear` / `loot/test_zone`：补 `kill @e[type=armor_stand,tag=loot_new]`，清掉残留的待落位标记。
- `loot/spawn` / `loot/test_zone`：开撒前先 `scoreboard objectives add loot_scan`（`sink` 的深度分要用，`scan_start` 也会补一次）。

**记一笔坑**：`execute positioned over` 的正确用法是 `execute positioned <x> <y> <z> positioned over <heightmap>`，Y 由高度图覆盖；
后面不要再跟坐标，`align` 之类照常接在它后面。

---

## 未发布 — 2026-12-13 · 战桥开局分队重写（人数不平均也能分队）

**修的问题**：`bridge:start` 的分队步骤会被静默跳过 —— 两人开局可以两人进同一队、另一边 0 人，而且 `dc_grace` 也不判负，一局就这么空转。根因是 `#solo` 旗子：

- `#solo` 只在 `start_impl` 里按 `#test` 赋值、在 `stop_impl` 里清零；`bridge:game/balance`（分队拉平）与 `game/check_players`（断线判负）都靠 `execute if score #solo br_tmp matches 1 run return 0` 整段跳过。
- `#test` 持久化在计分板里，只要它停在 1（调试残留、`start/test` 中途退出、崩溃后重启），`#solo` 就变 1，**拉平与判负同时失效**且没有任何提示。
- 现场证据：`logs/latest.log` 17:28:33 两人 `bridge:start` → 两人都拿到 `[蓝]` 前缀、红队 0 人，但 17:28:46 前后没有「蓝队获胜」播报（判负被一起跳过了）。

**改法**：

| 文件 | 改动 |
|---|---|
| `game/split` | **新增** 分队总入口：清观众陈旧队标 → 数已有队标 → 没队标的补进人少的那队 → 按 `auto_balance` 拉平 → 兜底保证两队都有人 |
| `game/count_one` / `game/split_one` | **新增** 两遍走：先数完所有已有队标，再分配（结果与实体遍历顺序无关） |
| `game/assign_red` / `game/assign_blue` | **新增** 加队标并同步 `#r` / `#b` |
| `game/set_red` / `game/set_blue` | 同步维护 `#r` / `#b`，公告与后续补队判断用实时人数 |
| `game/balance` | 守卫 `#solo matches 1` → `#n matches ..1`，不再依赖会卡住的旗子 |
| `game/check_players` | 同上；`#n` 只在开局写，2 人局掉一个时 `#n` 仍是 2，宽限与判负照常工作 |
| `start_impl` | 改用 `game/split`；人数门槛读 `min_players`；播报「分队完成：红 X 人 / 蓝 Y 人」；删掉 `#solo` |
| `game/late_join`、`game/join_now`、`game/join_red_now`、`game/join_blue_now` | **新增** `late_join=1` 时中途加入自动补队（对局中立刻送到己方出生点并发 kit） |
| `tick` | `late_join=1` 且状态 1..3 → 补队；其余情况仍进观战 |
| `game/start_build` | 只把「生存 / 冒险」的人拉进赛场（这一 tick 切成创造/旁观的不传送、不发 kit）；进队播报 |
| `join/auto` | 改为自动补进人少的那队；删除 `join/auto_red`、`join/auto_blue` |
| `config/init` | 新增 `min_players`(2) / `auto_balance`(1) / `late_join`(0) |
| `load`、`stop_impl` | `#test`、`#n`、`#r`、`#b`、`#diff`、`#side` 在 `/reload` 与 stop 时压回初值（自愈） |
| `status`、`help` | 显示实时两队人数与三个新配置项；帮助里补分队规则 |

**验证**：1~8 人 × 手动红/蓝/未分 × `auto_balance` 0/1 共 19,680 组穷举模拟 —— 无 0:N，`auto_balance=1` 时两队差恒 ≤ 1。详见 `docs/修复说明_战桥分队_2026-12-13.md`。

## 未发布 — 2026-12-13 · 基础物资落点：水面 / 非完整方块 / 花草

**问题**：地面物资（`opencase:loot/*`）用 `spreadplayers` 撒点。26.3 的 `spreadplayers` 会给每个落点跑 `Position.isSafe()`：
脚下那格必须**不是流体**、且属于 `#minecraft:entities_can_teleport_to`（= `#minecraft:blocks_motion`）。
于是水面、花草、雪层、藤蔓、睡莲这些位置会被反复重抽，物资永远刷不到上面 —— 水面点位 100% 丢失，花草点位同样被甩走。

**做法**（不再依赖 `spreadplayers`）：

- `loot/summon_point`：自己在 `[-116,116]²` 里掷 `dx/dz`，用 `dx²+dz² ≤ r²` 做圆内拒绝采样；抽到圆外不扣数量、下一 tick 重抽。
- 新增 `loot/scatter_one`（宏）：`execute positioned $(x) 0 $(z) positioned over world_surface ~ ~ ~ align xyz run summon ...`，Y 直接取 `world_surface` 高度图（= 最高非空气方块的上方一格）。水面、半砖、台阶、栅栏、墙、雪层、藤蔓、睡莲、花草、树叶都算地表。
- `loot/spread`：只负责收尾（清 schedule → `scan_start`），删掉 `spreadplayers`。
- `loot/scan_step`（下沉找树冠/屋顶下的空腔）：支撑面从「必须是非可替换方块」放宽为「只要不是空气」——水面、雪层、半砖、台阶、栅栏、花草、冰面都能托住箱子；仍然排除树叶（下沉就是为了钻到树叶/屋顶**下面**）。箱子本体所在格与头顶格依旧禁止水/岩浆。
- `loot/place` / `loot/fallback`：落位前先判 `#minecraft:replaceable`（并排除岩浆），点位那格被别的流程换成实心块就不再硬放，避免把墙/地板挖出一个箱子。
- `loot/test_zone`：改成自选锚点（脚下，`align xyz` 之后再读 `Pos`，避免负数向零取整偏 1 格），半径 110，30 个点。
- 删除 `loot/spread_at`（未被引用的 `spreadplayers` 宏，语义已失效）。
  - `pubb:help/opencase` 文案改为「地图中心半径 116 格（水面/半砖/花草上也会刷）」。

**没动的**：品质权重 6:3:1（`cfg_tier1/2`）、点位总数 `cfg_loot`、下沉比例/深度 `cfg_roof`/`cfg_roof_d`、室内固定点（`loot_indoor`，建图时埋好、不参与撒点）、发光/落地兜底链路、`loot/clear` 的清场口径。

**撒点范围**仍以地图中心 `(-120,-120)`、半径 116 为锚（落点 x/z ∈ -236..-4），不跟随 `zsetup` 的随机圈心 —— 否则会撒到图外的野地上。

改动前的快照：`.dsh_review/before_loot_surface/` 与 `.dsh_review/backup_before_loot_surface_*.tar.gz`。

---

## 未发布 — 2026-12-13 · 全模块基准校准（标准地面 = 世界方块 Y 107）

一次性把 31 个模块的 `y` 全部按同一口径重算，不再逐块微调。口径：

- **陆地**：把「水平可站层最多的那一层」放到 **107**；
- **水域**：把「开放水域最多的那一层」（顶层水方块）放到 **106**（标准 −1）；
- **山脉**：把「山脚层」放到 **106**（标准 −1）；
- **2×2 / 2×1 拼接组**（swamp / glacier / desert / mangrove）按四块（两半）合并统计取同一个 `y`，保证零公差可拼。

| 模块 | 判定 | 基准层 | 新 y | 旧 y | 变化 |
|---|---|---|---|---|---|
| endfield | 陆地 | 9 | **98** | 98 | 0 |
| volcano | 山脉 | 6（山脚） | **100** | 101 | −1 |
| iceground | 陆地 | 20 | **87** | 83 | +4 |
| pond | 陆地 | 6 | **101** | 102 | −1 |
| mountain | 陆地（−1 已撤销） | 9 | **98** | 101 | −3 |
| jungle | 陆地 | 5 | **102** | 100 | +2 |
| snowdin | 陆地 | 4 | **103** | 102 | +1 |
| kindom | 陆地 | 3 | **104** | 103 | +1 |
| sand | 陆地 | 4 | **103** | 101 | +2 |
| dragon | 陆地 | 6 | **101** | 102 | −1 |
| ocean | 水域 | 23 | **83** | 82 | +1 |
| cherry | 陆地 | 35 | **72** | 72 | 0 |
| spruce | 陆地 | 21 | **86** | 85 | +1 |
| white | 陆地 | 33 | **74** | 75 | −1 |
| stoneshore1 | 山脉（石岸） | 9（肉眼） | **97** | 101 | −4 |
| mushroom | 陆地 | 39 | **68** | 71 | −3 |
| swamp ×4 | 水域 | 37 | **69** | 67 | +2 |
| glacier ×4 | 陆地（冰面） | 24 | **83** | 82 | +1 |
| mangrove ×2 | 陆地 | 28 | **79** | 79 | 0 |
| desert ×4 | 陆地 | 39（合并） | **68** | 66 | +2 |
| brich | 陆地 | 33 | **74** | 73 | +1 |

- 权重全部未动，总权重仍 **2477**；y 范围 **68–104**，最低仍高于 `fill_module` 的地基下限 66。
- `stoneshore1` 的海滩层 6 与崖顶层 18 并列，按用户肉眼校准取 **97**。
- `mountain` 的山脉 −1 已按用户要求撤销：97 → **98**（改按陆地口径 107 − 9），其余模块不变。
- 跑图后人工微调：`iceground` 87 → **84**（−3）、`mountain` 98 → **102**（+4）、`sand` 103 → **102**（−1）。
- indoor 固定点位（8 个模块）与 endfield 的 `pit` 均按模块原点相对计算，改 `y` 不需要重做。

## 未发布 — 2026-12-13 · glacier 系列 Y −2

- `glacierld` / `glacierlu` / `glacierrd` / `glacierru`：84 → **82**（水面 109 → **107**，落进主带 105~108；冰/雪尖顶 131 → 129）。
- 权重不变（各 31），总权重仍 **2477**。

## 未发布 — 2026-12-13 · 第二轮 Y 微调（mangrove +2 / brich −2 / desert −1 / swamp −5 / spruce −2）

以当前注册表为基准，只动 `y`，权重不变（总权重仍 **2477**）：

- `mangrovelt` / `mangrovert`：77 → **79**（lt 地表 103~107、水面 106；rt 地表 107~110）
- `brich`：75 → **73**（地表 108 → **106**，树冠 114）
- `desertld` / `desertlu` / `desertrd` / `desertru`：67 → **66**（地表 108 / 107 / 105 / 106）
- `swampld` / `swamprd` / `swamplu` / `swampru`：72 → **67**（水面 110 → **105**，从「比邻居高 2~5 格会溢水」变成与主带齐平）
- `spruce`：87 → **85**（地表 108 → **106**）
- ⚠ `desert` 的 66 是**底板下限**：`fill_module` 从 y65 填到 `base−1`，base=66 只剩一层；再减 1 会让填充高度变负，不要越线。

## 未发布 — 2026-12-13 · 新增地图模块 brich（白桦林）

- `mapgen/modules` 追加 `brich`（模板 `pubb:brich`，与结构块存名一致）：`y = 75`（常用模块 102 − 27），权重 `94`（一般档 125 × 75%，125 × 0.75 = 93.75 取整）。
- 地表在自身 33 层 → 落图 **108**，树冠最高 116；林内小水塘水顶 75 + 27 = 102（低于地表，属封闭水塘，不外溢）。
- 新增结构 `data/minecraft/structure/brich.nbt`（48 × 48 × 48，DataVersion 5023，白桦原木/树叶、野花、灌木、滴水石与苔石）。
- 总权重 2383 → **2477**，brich 单格占比约 3.80%。

## 未发布 — 2026-12-13 · 新增沙漠四分之一：desertld / desertlu / desertrd / desertru

`desert` 按 2×2 连续切出四块，抽取时各自独立：

- `desertld` / `desertlu` / `desertrd` / `desertru`（模板 `minecraft:<同名>`）：`y = 67`（常用模块 102 − 35，目前最低的一档），权重各 `88`（一般档 125 × 70%，125 × 0.7 = 87.5 取整）。
- 地表在自身 37~44 层 → 落图后 104~111（ld 109 / lu 108 / rd 106 / ru 107），与主带 105~108 齐平；无水体。
- 地基只剩 `y 65~66` 两层（`fill_module` 从 65 填到 `base−1`），再往下就是地图底板，不能再压更低。
- 新增结构 `data/pubb/structure/{desertld,desertlu,desertrd,desertru}.nbt`（各 48 × 48 × 48，DataVersion 5023，沙/砂岩/仙人掌/枯灌木/干草；rd 带骨块，ru 带杜鹃与苔藓）。
- 总权重 2031 → **2383**，四块合计约 14.77%（每块约 3.69%）。

## 未发布 — 2026-12-13 · 新增红树林左右两半：mangrovelt / mangrovert

`mangrove` 按 2×1 连续切出左右两半（lt 左、rt 右），抽取时各自独立：

- `mangrovelt` / `mangrovert`（模板 `minecraft:<同名>`）：`y = 77`（常用模块 102 − 25），权重各 `31`（一般档 125 × 25%，125 × 0.25 = 31.25 取整）。
- 落图后：lt 地表 101~105、水面顶层水方块 104；rt 地表 105~108、红树冠最高到 124；lt 有地表水与睡莲，rt 的水只在地下 86~87 层的空腔里。
- 新增结构 `data/pubb/structure/{mangrovelt,mangrovert}.nbt`（各 48 × 48 × 48，DataVersion 5023，泥/红树根/红树原木与树叶/胎生苗 + 海草、藤蔓、滴水石）。
- 总权重 1969 → **2031**，两半合计约 3.05%（每块约 1.53%）。

## 未发布 — 2026-12-13 · 新增冰川四分之一：glacierld / glacierlu / glacierrd / glacierru

`glacier` 与 swamp 同样按 2×2 连续切出（四块水顶都在自身 24 层，同基准、零公差可拼接）；抽取时四块各自独立：

- `glacierld` / `glacierlu` / `glacierrd` / `glacierru`（模板 `minecraft:<同名>`）：`y = 84`（常用模块 102 − 18），权重各 `31`（一般档 125 × 25%，125 × 0.25 = 31.25 取整）。
- 冰川水面：顶层水方块 84 + 24 = 108、水面 109，比相邻模块地面（105~108）高 0~4 格；冰/雪最高升到 84 + 47 = 131。
- 新增结构 `data/pubb/structure/{glacierld,glacierlu,glacierrd,glacierru}.nbt`（各 48 × 48 × 48，DataVersion 5023，冰/浮冰/蓝冰/雪块 + 海水与气泡柱）。
- 总权重 1845 → **1969**，四块合计约 6.30%（每块约 1.57%）。

## 未发布 — 2026-12-13 · 新增沼泽四分之一：swampld / swamprd / swamplu / swampru

`swamp` 是世界中 **2×2 连续切出的零公差四分之一**（四块水顶都在自身 37 层、地面 35~38 层，基准一致，相邻可直接拼接）；抽取时四块各自独立，不保证同时出现：

- `swampld` / `swamprd` / `swamplu` / `swampru`（模板 `minecraft:<同名>`）：`y = 72`（常用模块 102 − 30），权重各 `75`（一般档 125 × 60%）。
- 沼泽水很深：顶层水方块在自身 37 层 → 世界 109、水面 110，比相邻模块地面（105~108）**高 2~5 格**，接边会溢水；
  若要水面与 ocean/stoneshore1 的 106~107 齐平，把 `y` 改成 `69` 即可。
- 新增结构 `data/pubb/structure/{swampld,swamprd,swamplu,swampru}.nbt`（各 48 × 48 × 48，DataVersion 5023，含睡莲/海草/甘蔗/藤蔓/萤火虫灌木）。
- 总权重 1545 → **1845**，四块合计约 16.26%（每块约 4.07%）。

## 未发布 — 2026-12-13 · 新增地图模块 mushroom

- `mapgen/modules` 追加 `mushroom`（模板 `pubb:mushroom`）：`y = 71`（常用模块 102 − 31；菌丝地表 71 + 39 = 110，地下水池在 71 + 17 = 88），
  权重 `94`（一般档 125 × 75%，125 × 0.75 = 93.75 取整）。
- 新增结构 `data/minecraft/structure/mushroom.nbt`（48 × 48 × 48，DataVersion 5023，菌丝与巨型蘑菇、洞穴空气、地下水池与一处岩浆）。
- 总权重 1451 → **1545**，mushroom 单格占比约 6.08%。

## 未发布 — 2026-12-13 · 新增地图模块 stoneshore1；dragon 权重下调

- `mapgen/modules` 追加 `stoneshore1`（模板 `pubb:stoneshore1`）：`y = 101`（常用模块 102 − 1；海面顶层水方块 101 + 5 = 106、水面 107，岸石最高 101 + 47 = 148），
  权重 `38`（一般档 125 × 30%，125 × 0.3 = 37.5 取整）。
- 新增结构 `data/minecraft/structure/stoneshore1.nbt`（48 × 48 × 48，DataVersion 5023，石岸：石/安山岩/砂砾/黏土/沙 + 海水与气泡柱、橡木与雏菊）。
- `dragon` 权重 50 → **25**（= `endfield` 的 50%）。
- `cherry.nbt` 同步为用户 16:07 重存的版本（地表分布不变，`y` 仍为 72）。
- 总权重 1438 → **1451**。

## 未发布 — 2026-12-13 · 地图模块 Y 微调（spruce +6 / cherry −4 / ocean −2 / white −4）

以当前注册表为基准，只动 `y`，权重不变：

- `spruce`：81 → **87**（地表 102 → 108）
- `cherry`：76 → **72**（地表 111 → 107）
- `ocean`：84 → **82**（水面 108 → 106）
- `white`：79 → **75**（地表 111 → 107）
- 总权重仍为 1438。

## 未发布 — 2026-12-13 · 新增地图模块 white

- `mapgen/modules` 追加 `white`（模板 `pubb:white`）：`y = 75`（常用模块 102 − 27；地表 75 + 32 = 107、苍白橡树冠最高 75 + 45 = 120），
  权重 `75`（一般档 125 × 60%）。
- 新增结构 `data/minecraft/structure/white.nbt`（48 × 48 × 48，DataVersion 5023，苍白之园：苍白橡木、苍白苔藓、吱吱之心、眼球花，来自 `saves/Shrimp and Ryu/generated/minecraft/structure/white.nbt`）。
- 总权重 1363 → 1438，white 单格占比约 5.2%；结构内没有箱柜，不需要 `indoor` 点位。

## 未发布 — 2026-12-13 · 新增地图模块 spruce

- `mapgen/modules` 追加 `spruce`（模板 `pubb:spruce`）：`y = 87`（常用模块 102 − 15；地表 87 + 21 = 108），权重 `125`（一般档，无折扣）。
- 新增结构 `data/minecraft/structure/spruce.nbt`（48 × 48 × 48，DataVersion 5023，来自 `saves/Shrimp and Ryu/generated/minecraft/structure/spruce.nbt`）。
- 总权重 1238 → 1363，spruce 单格占比约 9.17%；结构内没有箱柜，不需要 `indoor` 点位。

## 未发布 — 2026-12-13 · 新增地图模块 cherry

- `mapgen/modules` 追加 `cherry`（模板 `pubb:cherry`）：`y = 72`（常用模块 102 − 30；地表 72 + 35 = 107、树冠最高 72 + 45 = 117），
  权重 `125`（一般档，无折扣）。
- 新增结构 `data/minecraft/structure/cherry.nbt`（48 × 48 × 48，DataVersion 5023，来自 `saves/Shrimp and Ryu/generated/minecraft/structure/cherry.nbt`）。
- 总权重 1113 → 1238，cherry 单格占比约 10.1%；结构内没有箱柜，不需要 `indoor` 点位。

## 未发布 — 2026-12-13 · 新增地图模块 Ocean

- `mapgen/modules` 追加 `ocean`（模板 `pubb:ocean`）：`y = 82`（常用模块 102 − 20；顶层水方块 82 + 23 = 105、水面 106，与相邻模块地面 105~108 齐平），
  权重 `63`（一般档 125 的 50%，125 × 0.5 = 62.5 取整）。
- 新增结构 `data/minecraft/structure/ocean.nbt`（48 × 48 × 48，来自 `saves/Shrimp and Ryu/generated/minecraft/structure/ocean.nbt`）。
- 总权重 1050 → 1113，ocean 单格占比约 5.66%；不需要 `indoor` 点位（箱柜已烘进结构本体）。

## 未发布 — 2026-12-13 · 战桥审计修复

依据 `docs/审计报告_战桥_2026-12-13.md`（基线 `bd2fb22`，与线上副本 69 个文件哈希一致）。

### 严重

**单人开局守卫失效**：`bridge:start_impl` 用 `if score #test ... matches 0` 判断测试标记，但 `#test` 从未初始化，
`matches 0` 对「没有分数」恒假，守卫从来没生效过（日志 2026-12-13 14:22:58：单人开局 → 10 秒后被 `dc_grace` 判负）。
改为 `unless score #test ... matches 1`；`colorparty/start_impl` 同缺陷一并修。

### 修复

 - `arena/restore`：清理盒 `x=-871,dx=39`（只到 -832）改为 `x=-870,dx=36`，盖满战场 -870..-834。
 - `player/fall_out`：补 `br_death = 0`（与 `on_death` 对齐），避免「落水 + deathCount 同 tick」后多进一次复活。
 - `game/reset_tick`：UI 节流改为「自增 → 判 ≥10 → 清零」，与 `play_tick` 一致，复位期不再每 tick 刷 bossbar。
 - `game/time_up`：加 `#overtime` 守卫（加时期间 `timer` 恒为 0，原来每 tick 空转）；判胜统一调 `game/win`，消掉重复的三分支。
 - `tick` / `start_impl`：创造模式视为观众 —— 不再被拉进观战，也不计入「至少 2 人」的参赛人数、不自动分队；两处都用 survival/adventure 两条替代重复的 `gamemode=` 参数。
 - `debug/build_now`：去掉多余的 `arena/restore`（每次多搬 14.6 万方块）；`debug/restore_now` 无备份时改播报「先跑 debug/build」，不再谎报已还原。
 - 进球/胜利音效：`playsound` 体积 1 → 4（半径 16 → 64 格），场地两端都能听到。
 - `help`：配置行补 `dc_grace`。

### 文档

 - README 补 `bridge:debug/where`；修正「水面 64 / 判定 63」的自相矛盾、`debug/build` 提示语、以及「侧边栏被抢回」的实际兜底机制。

## 0.6.1 — 2026-12-12 · 游戏总流程修复

合并「第二轮流程审查报告」与会话内实机日志审计的结论。日志证据：2026-12-12 19:28:40 的 `/reload` 有 5 个函数加载失败，随后 19:31 那局退化（无 zsetup / 无物资 / 靠兜底空投起身 / 结算后又被空投拉回 state 4）。

### 严重

- **结算不再让空投复活状态机**：`game/settle`、`win`、`draw` 会先 `pubb:drop/stop` 并清掉 `skydiving` / 鞘翅 / 烟花 / 缓降 / 饱和；`drop/end` 增加「只认 state 3」守卫，杜绝结算后 `state = 4` 的幽灵局。
- **建图必须通过验收才算就绪**：`mapgen/finish` 硬校验「首次成功 + 重试成功 = 25 且失败 = 0」，否则走新增的 `mapgen/fail`：不挖地下、不标 `#map_ready`、不自动开局，并播报失败统计。
- **建图失败时大厅不再强推入场**：`lobby_launch` 的「超时 20 秒强制入场」在 `#map_failed = 1` 时失效。

### 流程时序

- **首次缩圈改为串行**：准备结束 → `shrink0`(479→239) → `zphase0` 显示进度条并等它跑完 → 才进阶段1。原来是与阶段1倒计时并行，`zphase0` 的接力分支也补了「第 0 段」的判断。
- 因此每局总时长增加 `cfg_s0`（默认 45 秒）；想保持原节奏请把 `cfg_s0` 调小（见 `docs/游戏流程与状态机.md`）。

### 建图健壮性
