# 变更记录

## 2026-12-29 · Duel 连弩双持跟踪修复（未升版，0.9.1）

- **双持误覆盖**：原 `duel:kits/crossbow/track_manual` 只在 `rims_ammo=0` 且主手不是连弩时才检查副手，且 `inspect_off` 与主手共用 `duel_bolt`；双持两把已装填连弩（尤其不同弹种）时副手记录会丢失或被覆盖。现改为每 tick 不依赖 `rims_ammo` 分别检查主/副手：主手弹种写 `duel_bolt`，副手弹种写新的独立计分 `duel_bolt_off`（两者均 0 普通 / 1 伤害 I / 2 伤害 II / 3 光灵）；`load` 新增 `duel_bolt_off` 与临时选箭槽 `duel_bolt_sel`，`equip`/`prepare_fighter` 初始化、`release_*`/`spec_leave` 清理，`shot_off` 弹匣打空只清 `duel_bolt_off`。
- **按手回装**：`refill_main` 从 `duel_bolt`、`refill_off` 从 `duel_bolt_off` 拷入 `duel_bolt_sel` 后走同一个 `select_refill`；`magazine_off`/`refill_off` 只读写 `duel_bolt_off`，`magazine_main`/`refill_main` 只读写 `duel_bolt`。副手药箭/光灵箭整匣连发与耗尽回退逻辑不变。PUBB 非 Duel 路径与 `shot_main/off` 的手选优先级不变。**未实机验证**，回归清单新增 D23。

## 2026-12-28 · Duel 统一报名审查修复（身份隔离、清理恢复、心跳/role、连弩药箭、原模式恢复）（未升版，0.9.1）

- **D1/D2 加载/结束清理**：`duel:on_reload` 先把 `duel_state=1` 归零，再依次 `duel:gamerule/release` → `duel:game/clear_identities`。`duel:tick` 在空闲(0..1)逐个 `release_fighter`/`release_spec`；对局(2..3)只由 `duel:game/clear_stale` 清理 `duel_match != #match` 的过期身份，本局已报到选手与观战者不受影响。`duel:game/cleanup` 先释放 gamerule（按 `rims:gamerule` owner 服务恢复服主原值），再分别清理选手/观战者：先清物品与效果、`restore_gamemode` 恢复模式、回主世界存点、去身份并重置 `duel_match/duel_gm/duel_bolt`；不再用裸 `tag @a remove` 通配清人。
- **D3 播报注释**：`duel:game/report_player` 更正为 `trace_out` 是 0.01 HP 单位（先除以 10 得到 0.1 HP 单位的 `#d10` 再拆分显示），`duel_heal` 本身已是 0.1 HP 单位（直接拆分显示）；换算逻辑不变。
- **D4/W1 统一报名 role 贯通**：`rims:signup/join_player(_core)` 与 `join_aux` 分别写 `#role=1/2`；核心白名单只允许 game `1..5、7`（天坑=6 不在列）；依次做计划归属/直开/跨玩法互斥/同玩法 role 冲突/主位满员检查后，才写 `rims_signup_game`、`rims_signup_role` 与 `rims_signup_seen=#clock`。`count` 只把 `role≠2` 计入 `#pending`、`role=2` 计入 `#aux_pending`；`leave_game` 先保存旧 role 再按类型播报；`duel:game/start` 只按 `scores={rims_signup_game=7,rims_signup_role=1|2}` 分流为选手/观战位并 consume。新增每 tick `rims:signup/heartbeat`：在线 pending 刷新心跳，掉线重连后 `rims_signup_seen != #clock` 者在 `expire_stale` 提示并释放占位，不影响仍在线者。`duel:signup/prune_non_overworld` 在 `duel:tick` 最前把离开主世界的 Duel pending 提示并 consume，不影响其他玩法报名。
- **W3 连弩手装特殊箭**：Crossbow Kit 新增 `duel:kits/crossbow/track_manual` + `inspect_main/off`：`rims_ammo=0` 时每 tick 从主/副手连弩的 `charged_projectiles` 识别手装普通箭/伤害 I/伤害 II/光灵箭，写入 `duel_bolt`（0/1/2/3）。`pubb` 的 `shot_main|off` 保留 PUBB 原路径，对 Duel 连发改走 `magazine_main|off`（按 `duel_bolt` 回装对应已装填投射物）；空匣手装首发走 `refill_main|off` → `select_refill`（优先延续实际手装弹种，库存耗尽按强效伤害→伤害→光灵→普通回退），弹匣打空清 `duel_bolt`，`equip`/`prepare_fighter` 重置。PUBB 玩家行为不变。
- **W4 原模式恢复与换图记录**：`prepare_fighter`/`prepare_spec` 在 `rims:transfer/leave_pit` **之前**记录 `duel_gm`（creative=1、adventure=2、spectator=3、其余默认生存=0），之后才退坑并 `duel:lobby/save_pos` 保存主世界坐标。`release_fighter`/`release_spec`/`duel:lobby/spec_leave` 均经 `restore_gamemode` 恢复原模式后回存点。`duel:maps/pick` 管理员固定图在提前 `return 1` 前也按 `#map_pool` 写入 `#last_map_p1` 或 `#last_map_p2`，下一局随机不再连续命中同一张。
- **文档/校验**：[报名流程](报名流程.md)、[回归测试清单](回归测试清单.md) 增补审查修复说明与 D14-D22 实机回归项。`tools/check_pack.py .` 通过（2174 个函数、7391 条引用、524 条宏、1377 条 JSON 命令）；`tools/check_loot.py .` 与 `tools/check_dimension_scope.py .` 通过（仅既有 WARN）；另跑一次性只读静态断言 **108 条全部通过**。**未在 Minecraft 客户端实机验证**（尤其连弩手装药箭/光灵箭整匣连发、离线重连心跳、对局中重连旧身份与天坑转场后的原模式恢复），需按回归清单 D14-D22 实测。

## 2026-12-28 · Duel 1v1 接入统一报名（先选模式、点击即报名；观战位随行入场）（未升版，0.9.1）

- **统一报名扩展（`rims:signup`）**：新增玩家分数 `rims_signup_role`（1=主报名位、2=辅助观战位）与全局 `#aux_pending`。`join_player` 写 `#role=1` 后转 `join_player_core`；新增 `join_aux` 写 `#role=2` 后转同一核心。核心保留“不限维度/当前计划归属/mode2/跨玩法互斥/重复报名”规则；同一 `game` 下已存在另一种 role 时提示先退出再切换，不静默改型。主报名位受 `#min/#max` 与满员检查，辅助位只计 `#aux_pending`、不占主位名额且不设上限。`count`/`status`/`load`/`consume`/`leave_game`、`rims:lobby/tick`（Duel 专用 BossBar）、`rims:signup/join`（Duel 计划分发到 `duel:join` 菜单）、`announce`/`announce_time` 全部适配 role 与 game=7；报名玩法现为六个（game 1..5、7）。
- **Duel 新报名入口**：`duel:join` 只显示模式选择菜单（正常单挑位/观战位、人数与退出提示）；点击 `[正常单挑]` → `duel:join/duel` 自动写入统一主报名位（持久化提示），点击 `[观战位]` → `duel:join/spectate` 自动写入辅助观战位。新增 `duel:signup/limits`（`#game=7,#min=2,#max=2`）、`duel:signup/check_full`（`duel_state=1` 且计划 phase3/mode1 时 `#pending>=2` 将 `plan_timer=1` 提前发车）与 `duel:leave`（已入场的 `duel_spec` 走 `spec_leave` 退出观战；其余走 `rims:signup/leave_game` 按 role 退统一报名）。`duel:start/open` 在确实成功开启新 Duel 计划时把选 Kit 的管理员自动报为正常单挑位；管理员若已预报名观战位会收到统一冲突提示而非被改型。`duel:plan/countdown_start/tick/enter`、`duel:tick`、`duel:status` 接入统一播报、tick、人数校验与状态显示。
- **观战位入场/退出**：`duel:game/start` 只消费 `rims_signup_pending` 中 `game=7` 的在线报名者，按 `rims_signup_role` 分流为 `duel_fighter`（role=1）或 `duel_spec`（role=2），再分别由 `duel:game/prepare_fighter` / `prepare_spec` 处理。正常单挑位与观战位在清包/传送前都会先 `rims:transfer/leave_pit` 退出天坑并保存回主世界坐标；观战位切换**旁观模式**后传送到 `duel:arena` 当前地图观战点，与选手同一次入场流程进入 Duel 维度，公告统计“已报名观战位 N 人已进入观战”。已报到观战位的玩家可用入场提示 `[退出观战]`（`/trigger duel_spec set 2`）或 `/function duel:leave` 返回主世界；对局中原有公告临时 `[点击观战]`（`/trigger duel_spec set 1`，仅主世界）保留给未预报名观战者的临时观战。未报名者不成为选手/观战位、不被传送。
- **取消保留与兼容**：`duel:plan/abort` 与 `duel:game/stop_signup` 保留全部统一 pending（正常单挑位与观战位），只清 wipe/状态/区块票据并释放槽位，`#abort_silent rims_signup` 负责去重播报并复位；倒计时不足 2 名主位只取消本次发车，等待下轮或重开。旧 `duel:lobby/join|leave` 保留为 `duel:join|leave` 包装；报名阶段 `trigger duel_join set 1|2` 转为打开菜单/退出；旧私有 `duel_pending` 仅在加载、入场、清理、取消时迁移移除；删除旧 `duel:lobby/signup_announce`。旧版“Duel 自己的触发器与名单”文档说明同步更新。
- **文档**：更新 [报名流程](报名流程.md)（新增 Duel game=7 专节、role/aux 统一模块、mode 表、跨维度退坑、Duel BossBar 与音乐）、[回归测试清单](回归测试清单.md)（新增 Duel 专项 D1-D13）、[README](../README.md)、[音乐播放](音乐播放.md)、[开场计划管理器](开场计划管理器.md)、[游戏流程与状态机](游戏流程与状态机.md)、[名称空间结构](名称空间结构.md)、[FBO 使用说明](FBO_使用说明.md)、[天坑模式](天坑模式.md)、[docs 索引](README.md)。2026-12-26 与更早的 CHANGELOG 条目保留为历史记录，不回写。
- **校验与边界**：`tools/check_pack.py .` 通过（2158 个函数、7350 条引用、524 条宏、1363 条 JSON 命令）；`tools/check_dimension_scope.py .` 通过（仅既有 9 条 PUBB WARN，无错误）；`tools/check_loot.py .` 通过（仅既有容量/历史源 WARN）；定向 grep 确认 `duel_pending` 仅剩兼容清理、无旧 `signup_announce` 调用、无 `abort_silent duel_tmp` 残留。工作区无 `git.exe`，未执行 git diff；本批仅做静态函数/引用/维度/战利品检查与代码审查，**未在 Minecraft 实机验证**报名菜单点击、旁观模式同传、取消保留、天坑退坑转场与旧 trigger 兼容，实机步骤待按回归清单 D1-D13 执行。

## 2026-12-29 · PUBB 显示范围分离与新伤害档位（26.4 隔离探针）

- 显示范围分离：A 当前圈的边界裁剪从玩家曼哈顿距离≤8格扩展到≤16格，B 预测圈保持≤8格；`area/init` 新增 `#c16000=16000`，`clip_h`/`clip_v` 按 `#r_style` 选择 `#c16000` 或 `#c8000`，`#r_d>#r_range` 提前返回、`#r_reach=#r_range-#r_d`；A/B 颜色与粗细（scale 3.20/1.80）、0.125格逐点连续、端点补发、水平 delta=0、竖向 delta=0.3（上下约0.6格）、Y=+0.48、缩圈期间隐藏预测圈与中心柱等保持上一版。`probe_render10.py` 输出 `ALL_OK True`：A 边界正好16格捕获326点、外移至16.1格后322点；B 边界正好8格捕获8点、8.5格后0点；非对称10×10目标捕获180点且全部L1≤8；缩圈期 B=0、完成后 B=100 且全部位于目标内；恢复真实宏后 line_x/line_z/render_player 无执行错误；日志仅剩基线 `fbo:plan/admit_minister` 错误，探针服已停止。
- 伤害档位：D0 基础伤害从 0.25/0.5/1.0/1.5/2.0/2.5 改为 0.1/0.5/0.75/1.0/1.25/1.5（tier1..6）；死斗缩到 0×0 时 `shrink/finish_final` 在清计划后写 `#z_d0=200`（2.0），档位仍为6；继续按 `D0×min(1+t/4000,3)` 每玩家每20tick结算一次。`cfg/dump` 与 `cfg/menu_border` 的显示文案、`area/init` 注释同步。`test_engine6.py` 输出 `ALL_OK True`：tier1..5 缩圈终态尺寸203/155/107/59/11，各档 D0 依次10/50/75/100/125/150（×0.01点），DM缩到0×0后 tier6/D0=200/has_plan=0；每档 t=4000/8000 均为2×/3×D0，终局 t=20/4000/8000/12000 为2.01/4.0/6.0/6.0。`check_pack.py` 通过（2201函数/7400引用/526宏行/1348 JSON命令行）。已同步 26.4.1 世界（data 文件一致、pack.mcmeta 一致、未带探针 zzprobe），需 `/reload` 或重进世界生效；未提交 git，未做真实客户端视觉验收。详见 [PUBB毒圈重构_实现记录_2026-12-29](PUBB毒圈重构_实现记录_2026-12-29.md)。

## 2026-12-29 · PUBB 毒圈边界与终局调整（26.4 隔离探针）

- 渲染性能/视野收紧（覆盖同条目较早的48格裁剪、near/force 与8步进描述）：边界裁剪阈值改为玩家曼哈顿≤8格（欧氏≤8，`#c8000`）；删除 far 分支与6个 far emit/step 文件，仅保留4个 near 专用步进函数及2条 near emit（全部 `normal`）；缩圈开始（`#z_shrinking=1`）后停止绘制 B 预测边界和中心柱，缩圈完成后恢复；补上 `#c10=10` 修复边界每10tick刷新，并移除 `#c48000/#c32000/#c1024m`。探针 `probe_render9.py` 输出 `ALL_OK True`：8格内捕获 A=70/B=100 且全部在范围内、8.1格外捕获0点，`shrinking=1` 时 B=0、`shrinking=0` 时 B=100，中心柱5tick/边界10tick节奏正确，日志仅剩基线 `fbo:plan/admit_minister` 错误；已同步 26.4.1 世界（各3171文件，源/目标 data 与 pack.mcmeta 一致），未提交 git。
 - 边界显示：A/B 四条边改为逐点连续粒子带（沿 clip 后线段每0.125格一点、端点精确补发、8粒/格；水平 delta=0 避免原版高斯散布越界，竖向 delta=0.3 即恢复并保留上下约0.6格宽度）；A 当前圈 dust scale 3.20（加粗）、B 预测圈 scale 1.80（变细），颜色保持天蓝/紫红；Y 为玩家相对 +0.48（较 +0.68 再下移0.2格）；near/force 仍按线段中点与玩家的水平距离32格切换。为避免每点四分支判断在多人靠角时耗尽命令链配额，`line_x`/`line_z` 循环前按样式/远近一次性选择 8 个专用 `line_<x|z>_step_<a_near|a_far|b_near|b_far>` 函数（删除旧通用 `line_x_step`/`line_z_step`）。`display/step` 与 `display/emit_point` 旧2格路径保持删除；`render_rect` 零尺寸守卫、0×0目标不生成退化边框；中心柱仅在 `has_plan=1 且 plan_fb=0` 时刷新。
- DEATHMATCH：tier6 计划边长由5改0（0×0），仍固定最终中心并缩60秒；tier6 `shrink/start` 直接提交 `plan_s=0`，`shrink/finish` 后 `has_plan=0`、`#z_s=0`，粒子和中心柱随之停止；`deathmatch/shrink` 标题与提示改0×0。
- 终局空投：`final/target` 改为全地图均匀随机（x/z 各 -120..119 方块、落点方块中心 -119.5..119.5，覆盖240×240格；函数内自行设置 `#two safe_zone 2`）；`final/air_start` 的5×5柱底地板掏空范围保持 final_center±2 不变；各相关注释/提示同步。加速段由1200t（60秒）延长到3600t（180秒）：仍首发延迟8秒，间隔在180秒内线性从160t压到20t，之后保持20t。
 - 探针（26.4，隔离世界，`test_engine5`/`probe_final5.py`/`probe_target_dist.py`/`probe_render6.py`）：`ALL_OK True`；tier1..5 尺寸203/155/107/59/11精确；tier6 计划 `(22,-67,0)`；DM 尺寸 9168→7334→5500→3668→1834→0 单调、终态 s=0/has_plan=0；间隔在 elapsed=3600t 时封顶20t并保持；全图落点1500次抽样的x/z均为 -119.5..119.5（bad=0），`#two=0` 时仍返回合法半整数；粒子/渲染宏执行无新增日志错误、零尺寸守卫生效、中心柱渲染可执行。后续逐点/专用步进复核：`probe_render7.py` 输出 `RENDER7_OK True`（四分支、端点、零长与96格长线段正确）；`probe_capture8.py` 输出 `CAPTURE_OK True`（A/B×near/far 逐点捕获0.6格6点、96格769点、端点完整且步长≤0.125）；冻结tick下单tick压力函数8条96格边完整执行到 `{x:-48.0d,z:48.0d}`，专用步进未触发命令链配额；reload后仅基线 `fbo:plan/admit_minister` 错误，探针服已停止。未做真实客户端视觉验收，未提交 git。详见 [PUBB毒圈重构_实现记录_2026-12-29](PUBB毒圈重构_实现记录_2026-12-29.md)。

## 2026-12-29 · PUBB 战利品表精简重构（原生加权外层，2560→543）

- 外层：Rare/Epic/Legendary 改为原生单池固定14/16/18次独立加权类别抽取，外权重用现有 OUTER 小整数（9类每行合计100），删除2013张 category_counts 枚举表与条件多项式权重；保留每类15%显式 empty（Material普通池也改为15%），保留 Rare/Epic 90/9/1、90/10 升档。
- 内容：普通池移除金剑/金矛、木斧/镐/锹/锄、非靴皮革三件与全部金甲；按规则精简多变种方块（颜色只留无色/白；木材树种保留；纯石质按26.4实际硬度每组一代表、圆石族保留），普通方块候选名减68项。特殊神器/遗器底材与 infinite 神器保留。
- 硬切 pubb:poor/medium/rich/care_package 四旧别名；保留 opencase 三别名和神灯/artifact 兼容链路。空投 Carepackage 的126张集合表、选五类与容量/神器保护暂不变；普通箱不再以27格溢出为约束。
- 生成物2560→543个pubb loot JSON，build_loot --check通过；check_loot替换为新的draft校验器（旧完整校验器已随基线zip冻结）；同一26.4探针世界 /reload 从38.187s降至5次中位0.866s（首次约1.09s），所有主要loot入口/opencase运行时可掉落。用户26.4.1实际客户端验收：战利品表测试通过；5次加载耗时2.1/1.7/1.8/1.9/1.9s，均值2.03s；2个后台Minecraft进程负荷下均值2.2s；加载耗时优化认定通过（约−34s）。详见 [PUBB战利品表精简重构_实现与验证_2026-12-29](PUBB战利品表精简重构_实现与验证_2026-12-29.md)。

## 2026-12-29 · PUBB 毒圈机制重构（以 7691cfa5 为基线，开发/初验 26.4）

- 毒圈核心重写为 `zone/area|planner|shrink|damage|display`：权威区域在 `zone_state`（初始481、中心 c∈[-120,119]），前向均匀规划→203/155/107/59/11，旧兼容镜像 `safe_zone.size_x/z/r` 只读派生；四边分别整数插值保证单调向内、终值精确；PUBB 不再驱动原版 worldborder（`apply_border`/`set_border`/`move_centre` 停用，arena 边界固定在 `center 0 0`、`size 10000000`、`damage amount 0`），毒圈仅由权威 current 与粒子显示；Deathmatch 在第五次缩完锁最终中心、切2.5档、固定180秒等待+60秒同中心缩到5×5。中心变更链经探针复核：`shrink/finish` 更新 anchor，tier5→6 时 `area/lock_final` 写入 `final_center`，planner 在 tier6 以固定中心规划，普通与 DM 每段目标中心一致。
- 伤害改为每玩家个人连续暴露 `t=20,40,…` 每20tick一次 `D0×min(1+t/4000,3)`（0.25/0.5/1.0/1.5/2.0/2.5），进安全区立即清零、断线冻结保留、死亡/结束只清个人数据、离线旧局编号隔离；伤害改用原版 `minecraft:out_of_world`（void），不再造成击退且无视护甲/保护附魔/抗性，每玩家20tick结算一次故冷却不影响毒圈逐次生效；`apply` 以 `zone_hit` 标签供 `killfeed/dmg_out_of_world` 区分毒圈（世界边界/34/9）与虚空（33/8），真实世界边界仍走 `dmg_outside_border`，`outside_border` 伤害类型标签恢复仅含 `minecraft:outside_border`；原 `pubb:zone` 自定义伤害类型已删除。
- 配置下限/默认值、空投680t兜底、轰炸实时当前圈、终局空投±2/5×5/final_center、旧 bd 距离伤害停用、locator_bar 接管、旧版进行中对局停止重置；A/B 粒子（A天蓝当前边、B紫红目标边 + 加强洋红中心柱 `color[1.00,0.30,0.85]` scale3.50 + end_rod 亮芯、y60..180每2格、独立每5tick刷新；边界每10tick、2格采样、48格内裁剪、>32格force、仅存活参赛者可见；四条边界 emit Y 由 +1.68 降至 +0.68）落地，详细默认值与验证见 [PUBB毒圈重构_实现记录_2026-12-29](PUBB毒圈重构_实现记录_2026-12-29.md)。
- 校验：check_pack、check_dimension_scope（回归断言已迁移到新权威状态）通过；26.4隔离服务端实测全部档位/DM的规划、单调插值、精确终值、档位切换、伤害数值、护甲/抗性绕过、吸收与 locator_bar，全部通过。未连接真实客户端：trace 实机记录、玩家重连与A/B视觉性能、26.4.1终验待后续；已知毒圈命中仍开启20tick原版受伤冷却（bypasses_cooldown只保证毒圈自身穿过），干净僵尸上紧接着的普通3点攻击只结算差值1点；最终改为原版 `minecraft:out_of_world`（void）后经复核同样如此且无击退，用户已确认接受该20tick底层受击冷却行为，详见实现记录。

## 2026-12-28 · PUBB 方块池收敛、护甲附魔无放回采样、空投火箭筒上限与自定义物品标识统一（未升版，0.9.1）

- Blocks：`BLOCK_GROUPS` 由旧名改为按工具分类的 `shovel/axe/pickaxe/misc`，显式维护 160 普通 + 27 无限（修复遗漏的白色混凝土粉末、橡木栅栏、橡木门、橡木活板门、圆石墙、TNT）；普通每件权 1、无限每件权 0.1，三档组权保持 `3:2:1:1 / 2:3:2:1 / 1:3:3:2`。普通方块数量统一为原生 `set_count` uniform 1..32 不再展开；三档改为引用四张共享组表（并保留 15% 空结果），普通方块去掉逐档稀有度章，空投方块仍为 legendary 普通-only 两 roll。羊毛保持锁定的 15 色。
- Armors：材质权重、四部位均衡与盾牌占非空结果的 8%（整体空 15%/盾 6.8%/其他护甲 78.2%）不变；随机附魔最终口径保持 1–5 条、权重 5:4:3:2:1，Mending I 另附，耐久仍有 5%–95% 区间；允许功能性互斥附魔共存，仅三叉戟 `channeling/loyalty/riptide` 三选一互斥。
- 空投火箭筒上限：`offer/carepackage/bulk/weapon` 由单池 `rolls` uniform 2..2 改为两池各 `rolls=1`：第一池 `rockets:weapon_core=3:2`，第二池固定 `weapon_core`；武器类别仍产出 2 栈，但每箱至多 1 件火箭筒族。每箱选到 weapon 概率 5/9、条件火箭 60%，故每箱出现/期望 1/3（33.33%）、8 种火箭各 1/24（4.17%）。生成器与独立 checker 同步校验两池结构、权重与 `rocket_max_per_box=1`；其他 bulk 和 material 规则不变，空投最坏栈数仍为 19。
- 自定义物品标识统一：`rims:rocket_{blast,purge,pearl}`→`rims:rocket_{shockwave,purifier,warp}`、`rims:trap_{pit,status}`→`rims:trap_{pitfall,dread}`、`rims:interfere_{pollute,erode,shuffle,corrupt}`→`rims:interfere_{pollution,erosion,shuffler,corruption}`；相应 loot table／give 入口、数据包函数、`loot_source`、`tools/build_loot.py`、`tools/check_loot.py`、`tools/build_enchant_probe.py` 与活动探针同步改名。直接切换，不保留旧 id 兼容；内部 storage `pubb:ext shuffle` 不是物品 id，保持不变；旧设计归档、退役原型和历史快照不改写。详见 [PUBB 扩展物品实现与验收](PUBB扩展物品_实现与验收.md#自定义物品标识统一2026-12-28)。
- 护甲/武器/工具附魔改用 76 个共享原生 item modifier（`pubb:enchant/<class>/<k>`），以临时 `minecraft:lure` 计数和 `filtered`+`random_chance` 实现无放回等概率槽位采样；三叉戟独占组为一个槽位，不预枚举附魔组合。请求条数超过槽位数时截断（三叉戟 5 条请求最多产出 4 条，盾牌实际最多 2 条）。
- 校验：重生成 2446 文件；`build_loot --check` 通过；独立 `check_loot` 通过（仅既有容量与历史源 WARN；输出 `rocket_max_per_box=1`、`rocket_per_box_percent≈33.33`、`rocket_each_per_box_percent≈4.17`）；隔离原版 26.3 探针直接调用与 k=2 共 120/120 次通过、无 `lure` 残留。旧 `build_enchant_probe.py` 与三张 probe 表同步。用户已实测上一版并反馈火箭筒抽取需收紧；本次两池调整后由静态生成、独立校验与隔离探针复核，未由 agent 重新做完整数据包实机开箱或 `/reload` 验收，也未同步 live。详见 [PUBB 战利品收敛（2026-12-28）](PUBB战利品收敛_2026-12-28.md)。

## 2026-12-27 · 空投roll收紧与异色食物附魔光效（未升版，0.9.1）

- 空投材料沿用 legendary 的普通/异色/empty权重（117/13/1760），但独立限制 rolls=8，不再直接沿用传奇本体12次；期望产出由6.5栈降为13/3≈4.33栈（普通3.9、异色0.433）。
- 其余8类空投 bulk 的 rolls 从固定3降为固定2；空投仍每次独立必抽神器/遗器池一次。平均总栈数从约19.0降为约13.36（约−30%）；空投最坏上界=神器2+金属1+(材料8+其余四类4×2=16)=19≤27，余量8，纯战利品表硬保证继续成立。
- 所有异色食物的原版/空投扁平化条目补上 minecraft:enchantment_glint_override: true，获得附魔光泽以便与普通食物区分；普通食物与火焰附加干海带不添加该覆盖。生成器与独立校验器同步，check_loot新增异色食物必须有glint、普通食物不得有显式glint的断言。
- 重生成2366文件；build_loot --check、check_pack、check_dimension_scope通过，check_loot除既有无关FBO kit/wool项外通过。

## 2026-12-27 · 非金属原材料重构为单一权重池（未升版，0.9.1）

- 以纯战利品表实现，不加入任何指令或运行时钩子。rare/epic/legendary 的 `offer/<档>/material.json` 各自改为一张直接权重池：16 种普通底材＋16 种对应异色变体＋1 个 empty；`rolls` 分别固定 4/8/12，每次 roll 独立，允许一次触发混出多种材料，每次产出 count=1 的独立栈。
- 普通:异色原始设计权重恒 9:1（条件于非空时异色占 10%）；三档权重为 rare 9/1/empty96、epic 81/9/empty1120、legendary 117/13/empty1760。件数服从二项分布而非均匀分布，均值仍为 2.5/4.5/6.5 件，异色期望 0.25/0.45/0.65 件。
- 删除普通三档全部 tint/material 结果表、固定模板、混合结果辅助表，以及空投专用 tint/material 副本；`offer/carepackage/bulk/material.json` 直接使用同一张 legendary 12-roll 权重池。材料相关从数千张互相引用的文件收敛为 4 张自包含表。生成文件 7031→2366，data 总计约 24.85 MiB。
- 容量口径：普通三档新最坏栈数上界 rare40/epic42/legendary44，接受原生随机溢出作为软上限。为继续硬保证空投每次一个神器或遗器（纯表无动态优先级），非材料空投 bulk 的 rolls 由 uniform3..4 固定为3；空投补给最坏=材料12＋其余四类4×3=24栈，加神器结果最坏2栈与金属1栈共27≤27格，checker 硬断言通过、余量0。
- 校验：build_loot --check 2366 文件一致；check_pack、check_dimension_scope 通过；check_loot 除既有无关 FBO kit/wool 项外通过，material_pool_rolls={rare4,epic8,legendary12}、期望件数误差0、原始权重9:1误差0。详见 [原材料单一权重池架构](战利品表原材料单一权重池_2026-12-27.md)。
- 体积优化：工具链生成的 JSON 改为紧凑机器输出（无缩进空格），静态校验器镜像同一格式；2366 个生成文件的解析语义、权重、条目和运行行为不变。仓库 data 由约24.87 MiB/4914文件降至17.73 MiB/4914文件，其中 loot_table 由14.02 MiB降至6.88 MiB（约-51%）；人工维护的生成器源码、loot_source 与设计文档仍保持可读排版。


## 2026-12-27 · 彻底移除混合药水（未升版，0.9.1）

- 混合药水功能整体下线并删除，不保留兼容入口、残留物品或降级路径。
- 战利品表：rare/epic/legendary 的 `offer/<档>/potion.json` 第一池只保留原版喷溅药水 34 种、滞留药水 7 种，共 41 种等权普通药水（85% 总权），另有 15% 空位；经验瓶第二池不变。投掷类空投补给 `offer/carepackage/bulk/potion.json` 同步按剩余普通药水重生成。`loot_source/pubb/offers/<档>/potion.json` 中全部 167×3 条旧混合药水记录已清除。
- 生成器/校验器：`tools/build_loot.py` 不再生成混合药水条目、配方和运行时代码；`tools/check_loot.py` 反向校验只能出现普通原版 splash/lingering（无 custom_effects）与经验瓶。
- 运行时：删除 `data/pubb/function/loot/runtime/mix/` 全部 7 个函数及 `loot/runtime/tick.mcfunction`；根 `pubb:function/tick.mcfunction` 不再调用 loot runtime tick。仅保留神灯事件驱动的 `runtime/load`、`runtime/lamp/*`。混合药水相关计分板临时量、存储、宏调用随函数一起消失；不再扫描或修改玩家背包/容器内的药水。
- 校验：生成 7031 个文件；构建一致性、check_pack、维度检查通过；check_loot 除既有无关的 `data/fbo/loot_table/kit/wool.json` 项外通过，runtime functions 3 / lamp_tables 8 / item_tags1 / advancements1 / macro functions0。
- 历史归档中的旧药水设计稿仅作史料，描述的功能已不存在。

## 2026-12-27 · 天坑新增无限迅捷 II、盾牌直接进入副手（未升版，0.9.1；本地改动，未上传 GitHub）

- **起始装备**：`pit:player/equip` 在 `loot give @s loot pit:kit/loadout` 后新增 `loot replace entity @s weapon.offhand loot pit:kit/shield`，盾牌直接写入副手槽，不再占用背包。`pit:kit/loadout` 随之从 4 池改为只发剑、斧、弓的 3 个固定池；箭仍由 `give @s minecraft:arrow 32` 发放，四件铁甲仍直接写入各自盔甲槽。新增独立单池战利品表 `pit:kit/shield`，只发 1 面仅带 `minecraft:unbreakable: {}`、无附魔的盾牌；铁斧仍为锋利 I + 耐久 II，与铁剑一致。入场与每次重生共用同一个 `pit:player/equip`，因此起始发放和重生补发行为一致。
- **效果**：`pit:player/effects` 在清除生命提升后新增 `effect give @s minecraft:speed infinite 1 true`，入场与重生获得无限时长的迅捷 II（`minecraft:speed`，amplifier 1，隐藏粒子和图标），同时保留跳跃提升 III、饱和与按转生档位的生命提升；转生刷新复用该函数，主动退场由 `pit:player/exit` 的 `effect clear @s` 一并清除。
- **验证**：本地 Minecraft 26.3 专用服务器测试世界（非真实主机存档），原版 26.3 客户端 `TestBot` 经约 0.16 秒延迟代理并以 `immediate_respawn=true` 运行。`pit:join` 入场、连续 3 次控制台 `kill` 后的自动重生，以及主动 `pit:leave` 后再次 `pit:join`，逐次用 `data get entity` 核对：主背包恰为铁剑（Slot 0，锋利 I + 耐久 II）、铁斧（Slot 1，锋利 I + 耐久 II）、弓（Slot 2，力量 I + 耐久 II）、32 支箭（Slot 3）；盾牌不在背包和盔甲槽，而在 `equipment.offhand`，带 `minecraft:unbreakable: {}` 且无附魔；四件铁甲分别穿在 head/chest/legs/feet，均为保护 I + 耐久 II + 不可破坏；8 件装备均带不可破坏；`active_effects` 每次均含无限时长 `speed` amplifier 1b、`jump_boost` amplifier 2b 与 `saturation`，生命 20。`pit:leave` 后背包/装备/效果清空且 `#state=0`，再次 `pit:join` 恢复同套配置，未出现“省掉盾牌或只留盔甲”等情况。
- **静态检查**：`tools/check_pack.py`（2057 个函数、7245 条引用、1290 个 JSON 有效）、`tools/check_loot.py` 与 `tools/check_dimension_scope.py` 均通过；仅余既有容量/历史 WARN。同步文档：`README.md`、`docs/README.md`、[天坑模式](天坑模式.md)、[天坑初始装备说明](天坑初始装备说明.md)、[天坑地图接口](天坑地图接口.md)、[回归测试清单](回归测试清单.md)、[名称空间结构](名称空间结构.md)。本轮只改函数/战利品表数据与文档，需要重载或重启服务器/重开世界使新战利品表与函数生效。

## 2026-12-27 · 修复天坑重生后只有盔甲、背包为空（未升版，0.9.1；本地改动，未上传 GitHub）

- **根因**：`pit:load` 把 `pit_health` 建成原版只读的 `health` 准则。`pit:player/on_death` 的 `scoreboard players set @s pit_health 0` 实际报 `Scoreboard objective 'pit_health' is read-only`，死亡玩家分数仍为 20；同一 tick 的 `pit:session/tick` 又用 `pit_health=1..` 判断复活，因此 `respawn` 抢先作用在生命值为 0 的旧身体上并清掉 `pit_dead`。原版随后把旧标签复制给新的空背包玩家，分数也仍为正，新玩家不会再触发补发，于是只穿走了盔甲而背包、快捷栏为空；网络延迟/即时重生会放大这个时序窗口。`pit:player/enter` 的 `scoreboard players add @s pit_health 0` 也是无效写入，一并删除。
- **修复**：[pit:player/on_death](../data/pit/function/player/on_death.mcfunction) 只负责战绩结算并加 `pit_dead` 标记，不再写只读的 `pit_health`；[pit:player/enter](../data/pit/function/player/enter.mcfunction) 删除多余的 `pit_health` 写命令；[pit:session/tick](../data/pit/function/session/tick.mcfunction) 仅对 `pit_dead` 且 `unless data entity @s {Health:0.0f}`（生命值已真正恢复）的玩家调用 [pit:player/respawn](../data/pit/function/player/respawn.mcfunction)。`pit_health` 只留给计分板和 HUD 读取，不再充当可清空的复活门闩。
- **验证**：本地 Minecraft 26.3 专用服务器测试世界用原版 26.3 客户端 `TestBot` 经 0.16 秒延迟代理、`immediate_respawn=true` 连续击杀 5 次：修复前稳定复现“旧尸被执行 respawn、新玩家空背包”；修复后每次测得的背包为铁剑/铁斧/弓/盾/32 支箭，四槽为四件铁头盔/胸甲/护腿/靴子，效果为饱和 + 跳跃提升 III，`Health 20.0f`、`pit_health 20`、`pit_deaths 0`，标签只剩 `pit_player`（无 `pit_dead`），每次重生分散到新落点。静态检查 `check_pack.py`、`check_loot.py` 通过，`git diff --check` 通过。修复已同步到真实主机存档的数据包目录并逐文件校验一致；主机已退出，下次进入世界即可生效。仅 `/reload` 在已有世界可重载函数，仍建议主机退出重开世界/重启服务器后再实机验收。
- **同步文档**：[天坑模式](天坑模式.md)、[天坑初始装备说明](天坑初始装备说明.md)、[回归测试清单](回归测试清单.md)。本次不涉及新维度、新群系或战利品表结构。

## 2026-12-27 · 天坑击杀赠金苹果、无自然刷怪与取消边界（未升版，0.9.1；本地改动，未上传 GitHub）

- **有效击杀额外发金苹果**：[pit:reward/kill](../data/pit/function/reward/kill.mcfunction) 在原有金币/经验/连杀结算之后增加 `give @s minecraft:golden_apple 1`，并让击杀奖励提示显示“金苹果 ×1”。只有 `pit:on_kill` 触发且通过 `#state=1` 与在坑内存活 `pit_player` 守卫的有效击杀才执行到这里；满背包按原版 `give` 规则掉落在击杀者位置。商店 60 金币金苹果保留。
- **天坑维度无自然刷怪**：新增 [pit:arena 群系](../data/pit/worldgen/biome/arena.json)，`natural_mob_spawns` 的怪物/生物/环境/水生/地下水生/地下水下等类别全部为空；[pit:arena 维度](../data/pit/dimension/arena.json) 的 `biome` 改为 `pit:arena`。`pit:session/begin` 在 `forceload` 之后、`map/wipe` 之前执行 `execute in pit:arena run fillbiome -64 -64 -64 63 319 63 pit:arena`，已生成区块与未生成区块都覆盖为目标群系，避免旧区块沿用原群系继续自然刷怪；只影响 `pit:arena`，不改 `gamerule doMobSpawning`/`spawn_monsters`，主世界与其他玩法照常刷怪。地图 `build` 内 `summon` 的自建实体仍可保留。
- **取消对局边界与高度拦截**：[pit:session/begin](../data/pit/function/session/begin.mcfunction) 成功建场后改为 `execute in pit:arena run worldborder set 59999968` 恢复原版最大世界边界，不再收窄为 ±57/114，也不限制高度；删除 `data/pit/function/map/check_bounds.mcfunction` 与 `data/pit/function/player/return.mcfunction`，[pit:session/tick](../data/pit/function/session/tick.mcfunction) 删除对 `map/check_bounds` 的调用。地图 `meta` 的 `#min_y/#max_y` 与 `storage pit:map active` 仅保留作范围元数据，核心不据此拦人、拉回或重置；`spawn` 只在入场与死亡重生时调用，跑出管理区/超出记录高度不会被拉回。天坑地图接口、一键退出与装备逻辑不变。
- **验证**：本地 Minecraft 26.3 专用服务器（测试世界，非真实主机存档）同步改动并重启后，备份并移走 `pit:arena` 已生成区块强制重生成：`if biome 0 0 0 pit:arena` 通过、`fillbiome` 报 `No biome entries were changed`；`gamerule spawn_monsters` 仍为 `true`；`worldborder get` 为 `59999968`；`pit:session/begin` 后 `#state=1`、边界仍 `59999968`，`pit:session/tick` 可执行，`pit:stop` 后 `forceload query` 无强制加载区块；服务端无函数/维度加载错误。静态检查 `check_pack.py`（2057 个函数、7245 条引用、521 条宏行、1290 条 JSON 命令行）、`check_dimension_scope.py`、`check_loot.py` 通过（仅既有 9 条 PUBB WARN）。真实客户端击杀发放金苹果、无自然刷怪体感与无边界行为尚未实机验证；击杀发放链由原版 `pit:on_kill` 触发与静态检查确认。仅 `/reload` 不会注册新增群系，旧包/改群系后会出现找不到 `pit:arena` 的报错，主机更新整包后必须退出重开世界或重启服务器。
- **同步文档**：[天坑模式](天坑模式.md)、[天坑地图接口](天坑地图接口.md)、[回归测试清单](回归测试清单.md)（T1/T5/T6 更新，新增 T7）、[名称空间结构](名称空间结构.md)、[文档索引](README.md)、仓库根 [README](../README.md)。

## 2026-12-27 · 天坑四件铁甲入场直接穿戴（未升版，0.9.1；本地改动，未上传 GitHub）

- [pit:player/equip](../data/pit/function/player/equip.mcfunction) 保留 `loot give @s loot pit:kit/loadout` 发放铁剑/铁斧/弓/盾牌，并新增四条 `loot replace entity @s armor.head|chest|legs|feet loot pit:kit/armor/{helmet,chestplate,leggings,boots}`：入场与死亡重生补发时，四件铁甲直接写入对应盔甲槽，不再占用背包；属性与附魔不变。
- [pit:kit/loadout](../data/pit/loot_table/kit/loadout.json) 从 8 个固定池拆为 4 个固定池（剑、斧、弓、盾）；四件护甲的不可破坏与保护 I + 耐久 II 拆到 `data/pit/loot_table/kit/armor/` 下 helmet/chestplate/leggings/boots 四张单池表。箭仍由 `give @s minecraft:arrow 32` 发放，发放入口仍只有 `pit:player/equip` 一处。
- 验证：`tools/check_pack.py .` 通过、`tools/check_loot.py .` 通过；本地 Minecraft 26.3 专用服务器（测试世界）对测试僵尸执行四条 `loot replace entity ... armor.*`，`data get entity` 的 `equipment.head/chest/legs/feet` 四槽均为对应铁甲且带 `minecraft:unbreakable: {}`、`minecraft:enchantments {protection:1, unbreaking:2}`；`pit:kit/loadout` 抽检只产出剑/斧/弓/盾 4 件且附魔正确。真实玩家的 `@s` 入场/重生穿戴与客户端显示尚未实机验收。
- 同步文档：[天坑初始装备说明](天坑初始装备说明.md)、[天坑模式](天坑模式.md)、[天坑地图接口](天坑地图接口.md)、[回归测试清单](回归测试清单.md)。主机更新整包后需重开世界/重启服务器使新战利品表与函数生效，仅 `/reload` 在已有世界可重载函数与数据包表，但本改动不涉及新维度。

## 2026-12-26 · PUBB 战利品表综合更新（未升版，0.9.1）

- PUBB 战利品六类/十类重设计、逐抽升档与范围扩充、运行时开箱附魔与混药、空投结构等综合修改已汇入 main。
- 非金属原材料（16 种 tint 底材）最终口径：先抽底材与件数 K（rare 1..8 / epic 1..12 / legendary 1..16），每件独立 10% 异色（T ~ Binomial(K, 0.1)）；混合结果用双 pool 辅助表同时产出普通 K-T 个与异色 T 个，总件数恒为 K。
- 共享确定性模板 + 双池辅助：48 张结果表、1,152 张模板、3,424 张混合辅助；普通三档材料占用由自包含展开版 11.52 MiB 降至约 3.15 MiB。
- 运行时核验（原版 26.3 无头服务端）：rare/epic/legendary 各抽样 60/35/25 次，含异色掉落 15/16/14 次；混合结果均实际产出两叠。修复详情与边界见 [最终修复记录](修复记录_战利品原材料逐件异色_2026-12-26.md)。
- 文档整理：全部 dated 设计分析、纪要、旧验收、审计与历史修复说明归档至 docs/archive/，总索引见 [文档索引](README.md)。


> 上传记录约定：每次上传 GitHub 的变更在顶部登记；上传时间取实际推送时刻，精确到秒（UTC+08:00）。条目名只用于标记这次上传，不代表版本号；版本仍以 `pack.mcmeta` 和各处版本串为准。

## 2026-12-26 20:54:00（UTC+08:00）— 统一大厅 BossBar/音乐、跨维度报名与天坑内报名转场

**上传时间：2026-12-26 20:54:00（UTC+08:00）**
**状态：已推送至 GitHub 的 `origin/main`；版本号未变。本条目是同日 13:43:43“五玩法统一报名、天坑随时独立直入”批次的晚补充，并汇总下面两条本地记录。**

- **统一大厅 BossBar `rims:lobby`**：新增 `rims:lobby/load|start|tick|stop`。`rims:plan/begin_countdown` 在 `plan_ticks>=1` 时统一启动 `rims:lobby/start` 并播 cue 0 随机大厅曲（`rims:music/lobby`）；`rims:plan/tick_countdown|tick_hold` 调 `rims:lobby/tick`（phase3 显示倒计时秒数，mode1 额外显示在线且属于当前 `plan_game` 的已报名人数；phase5 固定 `场地准备中 · 请稍候…`、value 0 不越界）；`rims:plan/enter|cancel|release` 统一 `rims:lobby/stop`（`bossbar remove rims:lobby`）。`rims:lobby/load`（由 `rims:plan/load` 调用）负责初始化并兼容移除旧版残留条 `rims:lobby` 与 `phase_barwait`。
- **旧大厅条/独立音乐退役**：PUBB 的 `plan/countdown_start|tick|hold` 不再创建/更新/移除 `phase_barwait`，`pubb:game/stop` 去掉旧条残留清理；SWON 删除 `swon:ui/lobby_bar` 与 `swon:ui/build_bar`（`swon:phase` 只在入场后显示转场/灾害/终局），`swon:lobby/tick` 不再自行播报报名秒数/人数，统一走 `rims:signup/count|admit_check|tick`、`swon:lobby/finish` 播报改为通用条；`swon:lobby/cancel`、`swon:game/finish` 等停止音乐并尊重 `#abort_silent`；FBO `plan/countdown_start|tick` 也改走统一音乐/条与 `rims:signup/tick`。色盲派对 `game/to_countdown` 隐藏自己的 `colorparty:round` 生成进度条（mode1 建图备场阶段仍可显示生成进度），`round/start` 后恢复为回合条；统一倒计时/等场地期间顶部只有 `rims:lobby`。战桥 `ui/setup|update` 移除旧大厅条改写；`rims:plan` 各玩法入场/取消/结算兜底均停曲（大厅曲经 `rims:music/play` 先 stop 再放，不会与入场 cue 叠音）。
- **报名不再限制维度**：`rims:signup/join_player` 去掉主世界检查；`swon:join`、`fbo:join` 去掉主世界守卫，只保留角色/对局中/清场中/满员等业务限制。玩家在下界、末地、其他自定义维度或天坑对局中都可以报名任一玩法并候场；遇战桥/色盲派对模式门槛、跨玩法计划冲突、重复/满员仍按原规则拒绝。`fbo:ministerstart` 仍只允许主世界管理员调用（调试发车本身仍要求主世界），其自动登记调用者改走通用 pending(game5) 并保留冲突/满员/状态守卫。
- **入场前统一退出天坑**：新增 `rims:transfer/leave_pit`（若有 `pit_player` 标签则调 `pit:leave` 并提示已为其他玩法入场退出天坑；随后不 return，交回调用方继续入场）。接入点：PUBB `pubb:zone/start/begin`（报名者清包前）、战桥 `bridge:plan/lobby`（每个选中候选者传送/分队前）、色盲派对 `colorparty:round/first`（`cp_joined` 成员加入 `cp_alive`/传送前）、SWON `swon:lobby/finish`（pending→`swon_participant` 后、`swon:dim/enter` 前）、FBO `fbo:player/prepare`（保存回城点/清包前，回城点落在主世界）。未报名者、非天坑玩家不受影响；仍留在天坑对局的已报名者不会被提前拉走。
- **文档**：更新 `docs/报名流程.md`（晚补充说明、统一大厅血条与音乐、跨维度与天坑转场、入口/状态口径、验证小节）、`docs/游戏流程与状态机.md`（晚补充、入场前退坑步骤）、`docs/音乐播放.md`（cue 0 触发点、统一大厅 BossBar、停止策略）、`docs/开场计划管理器.md`（begin_countdown/enter/cancel/release 契约与统一界面/音乐/退坑）、`docs/天弃之子实现状态.md`、`docs/FBO_Force_Back_Others.md`、`docs/FBO_使用说明.md`、`docs/回归测试清单.md`（新增 G1-G8 晚批专项并修订 P2/M1/R3/R4/R7）、`README.md`。
- **静态验证（本地，合并远程后）**：已 rebase 到远程最新 `6e6ef30`（保留 PUBB 战利品/附魔与文档整理的新提交），并保留 `docs/回归测试清单.md` 两侧历史用例。`check_pack.py .` 通过（2040 个函数、7172 条引用、510 条宏、1292 条 JSON 命令行）；`check_dimension_scope.py .` 通过（仅 9 条既有 PUBB WARN）；`check_loot.py .` 通过（仅既有 3 条 PUBB 源目录 WARN）；`git diff --check` 通过；定向 grep 确认业务函数不再创建/查询 `phase_barwait`/`lobby_bar`/`build_bar`（`phase_barwait` 仅剩 `rims:lobby/load` 兼容移除），`rims:transfer/leave_pit` 已接入五个玩法入场链。改动文档统一转为 LF 行尾。
- **推送前复核（2026-12-26）**：逐项复核统一大厅启动/停止与钩子时序、跨维度报名、`rims:transfer/leave_pit` 到各玩法入场链的上下文，以及天坑独立直入的退出流程；未发现需要新增代码修复的确定问题。修正 `docs/FBO_Force_Back_Others.md` 和 `docs/开场计划管理器.md` 中残留的“FBO/SWON 报名只能主世界”旧描述，与晚批实际行为及顶部说明统一。全部改动仅做了静态检查；Minecraft 实机回归仍以本条下的“未实机验证”及 `docs/回归测试清单.md` G1-G8 为准。
- **合并后兼容修正**：远程最新 `check_loot.py` 拒绝 `data/fbo/loot_table/kit/wool.json` 的 `minecraft:uniform` 固定 64 数量 provider；改为原生常量 `"count": 64`（羊毛包仍发 64 个），全量检查通过。
- **未实机验证**：统一 `rims:lobby` 条在五玩法 mode1 / `bridge:start/test` / `colorparty:start/test` 的显示与进度、phase5 value0、旧条重载清理、统一大厅曲与入场曲切换、跨维度/天坑对局内报名、入场自动退坑与回城点、以及同一 tick 多钩子等均需按回归清单 G1-G8 在真实客户端/测试服验证；本批只改了函数/标签/文档，未改资源包、维度与地图结构。

## 2026-12-26 13:43:43（UTC+08:00）— 五玩法统一报名、天坑改为随时独立直入

**状态：已随顶部 2026-12-26 20:49:25 批次推送至 GitHub 的 `origin/main`；标题保留此前本地记录时间，版本号未变。**

- **报名范围统一**：PUBB、战桥、色盲派对、天弃之子（SWON）、FBO 五个小游戏共用 `rims:plan` mode1 报名倒计时与 `rims:signup` 一套名单（`rims_signup_pending` + `@s rims_signup_game`，game 1..5），不再有 SWON/FBO 私有候场标签、私有报名入口、独立倒计时或绕过统一规则的特殊开报路径。`rims:signup/join` 点击分发补 `game=4 → swon:join`、`game=5 → fbo:join`；`rims:signup/join_player` 守卫 `#game` 只接受 1..5 并提示跨玩法/直开不可报名；`rims:signup/load` 清理旧存档残留的 `game=6`（天坑候选）pending；`rims:load`/注释同步五玩法口径。
- **天弃之子（game=4）**：`swon:join` 改为 `swon:signup/limits` → `rims:signup/join_player`（主世界、空闲或本玩法报名中可报，对局中拒绝）；`swon:leave` 只退自己的统一 pending，不会误清其他玩法候场，进场后仍禁止中途退赛；新增 `swon:signup/limits` 从 `swon_cfg cfg_min/cfg_max` 下传上下限（默认 1..100，保留合法单人；`cfg/clamp`/default 补越界兜底与 `max≥min`）。`swon:plan/countdown_start` 调统一 `announce`，`swon:lobby/tick` 每 tick 同步统一人数与 `rims:signup/tick` 整秒播报，`plan/hold` 等场地时继续按统一名单计数；`swon:lobby/finish` 到点走 `rims:signup/admit_check`，mode2 `swon:start` 也要求至少一名已报名者（无人报名提示并取消、不再自动拉全服），随后清掉旧参赛身份、仅把在线 `pending(4)` 通过 `swon:plan/admit_player` 转 `swon_participant` 并 consume，再进场；`swon:game/start` 只统计带 `swon_participant` 且已在 `swon:arena` 的报名者，不再自动吸纳场地内路人；`swon:lobby/cancel` 保留统一名单、尊重 `#abort_silent rims_signup` 并复位；`swon:lobby`/`swon:start`/`status`/`help` 等文案、状态与超时取消同步；`swon:load`/game/stop 等复用 `rims_plan`/`rims_signup`。
- **FBO（game=5）**：新增 `fbo:signup/limits` 下传 `fbo_cfg` 的 `min_players..max_players`（默认 2..8）；`fbo:join`/`fbo:leave` 统一走 `rims:signup/join_player`/`leave_game`（主世界；对局中与清场备场中拒绝；空闲与报名中可进退）；`fbo:plan/countdown_start` 调 limits → 统一 announce，`countdown_tick` 每 tick 仅更新 `#signup` 快照再调统一 tick（整秒公告不再重复、旧 `lobby/signup_announce|tick|finish` 改为兼容转调）；`fbo:plan/enter_signup` 置状态 0 → limits → `rims:signup/admit_check` → `fbo:game/start`；`fbo:game/start` 人数校验改读 `rims:signup/count`，发车只把在线 `pending(5)` 转 `fbo_participant` 并 consume，不再认同旧 `fbo_pending`；人数不足/超限/建图失败的 `fbo:game/abort_start` 与 `fbo:plan/abort` 统一使用 `#abort_silent rims_signup` 并清理复位，取消/失败保留统一报名名单、不发车、不传送/清包；`fbo:plan/admit_minister` 自动把调用者写入统一 `pending(5)`（已报名其他玩法则拒绝且不抢占；满员/非主世界/非玩家同样拒绝，保留临时 `min_players=1` 调试能力），`ministerstart` 正常发车后恢复配置；`fbo:load`/`on_reload` 兜底并清理旧 `fbo_pending`；`fbo:status` 报名人数改读统一统计；`fbo:stop`/`lobby/signup_cancel` 保留统一名单并只释放自己的计划槽。
- **天坑完全退出报名/开场计划**：删除 `data/pit/function/plan/*`（6 个钩子）与 `data/pit/function/signup/limits.mcfunction`；`pit:start` 改为与 `pit:join` 等价的随时直入入口（普通主世界玩家可用；空闲时 `pit:load` → 主世界/未在本局检查 → 立即 `pit:session/begin` 建场并 `pit:player/enter`，运行中先幂等 `session/activate` 再中途加入），不设报名/候场/倒计时/人数门槛；`pit:leave` 去掉候场分支，只处理局外提示或局内退出；`pit:stop` 只结束天坑会话；`pit:status` 空闲文案提示随时 `/function pit:join`；`pit:help`/`config/defaults` 移除报名相关命令与 `signup_time`/`min_players`/`max_players` 配置；`pit:session/begin` 不再读计划或 `req_*`；`pit:session/stop|tick`、`player/enter|hud|respawn|return` 清理旧“等待发车/候场”语义，天坑不再写任何 `rims_plan`/`rims_signup` 业务分数或调用 `rims:plan/*`（`player/enter` 仅保留清理旧版 game6 标签的迁移行）；`rims:plan` 的钩子表/`open`/`taken`/`status`/`load` 移除天坑（`plan_game`/`#game` 只认 1..5，互斥只覆盖五个报名玩法），`data/probe/function/anomaly.mcfunction` 删除天坑与各玩法的互斥误报（保留五个报名玩法间互斥与计划脱节检查）。
- **文档**：新增 `docs/报名流程.md`（五玩法统一报名入口/名单/限制/时序/迁移/天坑独立口径）；重写 `docs/回归测试清单.md` 的报名专项为 R1-R18 五玩法 + T1-T6 天坑独立直入并更新 P6-P19；更新 `README.md`、`docs/README.md`、`docs/名称空间结构.md`、`docs/天坑模式.md`（命令/配置/文件树 50 函数/验收/验证）、`docs/天坑初始装备说明.md`、`docs/天坑地图接口.md`、`docs/开场计划管理器.md`、`docs/游戏流程与状态机.md`、`docs/FBO_使用说明.md`、`docs/FBO_Force_Back_Others.md`、`docs/FBO_地图接口.md`；`tools/check_dimension_scope.py` 更新天坑相关断言。本条目及上述文档中凡标注“未实机/待测”的流程均未在真实客户端逐项执行。
- **静态验证（本地，改动后）**：`python tools/check_pack.py .` 通过（2026 个函数、7112 条引用、506 条宏、1308 条 JSON 命令行）；`python tools/check_dimension_scope.py .` 通过（仅 9 条既有 WARN，无新增）；`python tools/check_loot.py .` 通过（仅既有 3 条 PUBB 食物容量 WARN）；`git diff --check` 通过；定向 grep 确认 `data/fbo|swon|pit|probe` 无残留 `swon_pending`、`fbo_pending` 业务引用（仅显式迁移清理行）、`pit:plan`/`pit:signup` 引用、旧 `#abort_silent fbo_tmp` 及报名玩法 game6 判断；`data/pit/function` 共 50 个 mcfunction、无 `plan/`/`signup/` 目录，`pit` 不写 `rims_plan`/`rims_signup`。
- **未实机验证**：SWON/FBO 新统一报名完整客户端流程（含按钮、倒计时公告、人数不足/超限/取消/重开）、FBO `ministerstart` 自动登记/冲突拒绝/名单消费、天坑与另一报名玩法并行运行及 `probe/anomaly`、旧存档 `game6`/`fbo_pending` 迁移、100 人上限等均需按回归清单测试；若测试服此前运行的是带旧天坑报名的版本，更新数据包后请 `/reload`（只改函数/标签/文档时）并清理/确认旧标签；旧 world 的 `fbo_pending`/`swon_pending` 会在加载/reload 迁移清理。


## 2026-12-25 23:44:17（UTC+08:00）— 天坑地图接口、一键退出与不可破坏装备

**状态：已随顶部 2026-12-26 20:49:25 批次推送至 GitHub 的 `origin/main`；标题保留原本地记录时间，版本号未变。**

- **一键退出**：`pit:player/enter` 入场后额外发一条私聊提示；与 `pit:player/hud` 行动栏原有的常驻 `[一键退出]` 一致，点击执行 `/function pit:leave`（红字按钮，悬停说明“立即离场，保留战绩；最后一人退出自动结束对局”）。离场仍走既有 `pit:player/exit` / `pit:session/stop`：回主世界、恢复生存与出场状态、保留持久档案；只影响点击者，最后一名玩家退出即收尾。
- **装备（9 项起始物品：8 件不可破坏装备 + 箭）**：`data/pit/loot_table/kit/loadout.json` 的 8 个物品池全部带 `minecraft:unbreakable: {}`：铁剑（锋利 I、耐久 II）、**新增铁斧（锋利 I、耐久 II，与剑附魔一致）**、弓（力量 I、耐久 II）、**新增盾牌（仅不可破坏，无附魔）**、铁头盔/胸甲/护腿/靴子（各保护 I、耐久 II）；箭仍为 32 支。`pit:player/enter`/`respawn`/`return` 继续统一调用 `pit:player/equip` 清包后按此表发放。
- **地图接口**：新增 `pit:map/{resolve,wipe,build_failed,check_bounds,list}` 与 6 个函数标签 `#pit:map/{meta,build,spawn,info,tick,cleanup}`；`pit_cfg map`（1..999，默认 1）选择活动图，`#map pit_tmp` / `#map_ok` / `#min_y` / `#max_y` / `#dy` / `#build_ok` 记录解析结果，`storage pit:map active` 保存 `{min_y,dy}`。`session/begin` 先解析地图→占区块→清空气→调用 `#pit:map/build`，未回报成功则播报失败、清理并回退（不置运行态、不拉人、保留候场）；`player/enter|respawn|return` 的落点统一走 `#pit:map/spawn`，`session/tick` 调用 `#pit:map/tick` 并校验活动图高度/边界，`session/stop` 调用 `#pit:map/cleanup`；`#pit:map/info` 供 `pit:map/list` 列出已注册地图。经典图拆到 `pit:maps/arena/{meta,build,spawn,info}`；新增 `pit:maps/_template/`（10 个空壳/示例函数）与注册说明。`pit:help`/`pit:status` 增加地图信息。
- **顺带修复旧 bug（本地测试发现）**：原 `session/begin` 与 `stop` 的 `forceload add/remove -4 -4 4 4` 在 Minecraft 中是**方块坐标**，只覆盖区块 -1..0 的 2×2=4 块，而天坑场地需区块 -4..3 共 64 块，导致清场/建图跨未加载区块失败、上一局方块残留。现统一改为 `forceload add/remove -64 -64 63 63`；管理区清空改为 `pit:map/wipe`（x/z -57..57、y -16..80，115×115×97 全空气，49 条 fill）。`tools/check_dimension_scope.py` 同步把 `pit:session/begin` 的音效/清理断言从 2 条调为 1 条（允许地图 `build` 自建实体，由 `cleanup` 或下次建场清掉）。
- **文档**：新增 `docs/天坑地图接口.md`（配置、管理区、钩子契约、模板、排错、验证）；更新 `docs/天坑模式.md`（一键退出、命令、`map` 配置、文件树 69 文件/58 函数、验证记录与验收项）、`docs/天坑初始装备说明.md`（9 行清单/8 池、铁斧、盾、全部不可破坏与验收）、`README.md`、`docs/README.md`、`docs/名称空间结构.md`。
- **验证（本地 Minecraft 26.3 专用服务器，测试世界非真实主机存档）**：拷贝改动后建场成功（`#state=1`、`#build_ok=1`、forceload query 64 区块、管理区测试石头清除、经典图地板/墙/徽记/边界就位）；`map=1` 解析与 `map=42/0` 回退 1 通过；`pit:stop` 后 forceload 清空；`loot insert` 抽样并用 `data get block` 核对 8 件物品 `minecraft:unbreakable: {}`、剑斧锋利 I + 耐久 II、弓力量 I + 耐久 II、甲保护 I + 耐久 II、箭 32 支。
- **静态检查（改动后）**：`python tools/check_pack.py .` 通过（2031 个函数、7118 条引用、506 条宏、1335 条 JSON 命令行）；`python tools/check_dimension_scope.py .` 仅既有 WARN；`python tools/check_loot.py .` 通过（仅既有 3 条 PUBB 食物容量 WARN）；`git diff --check` 通过。
- **未实机验证**：真实客户端点击行动栏/私聊 `[一键退出]`、玩家实际入场/重生/越界的 `spawn` 钩子、新增第二张图的注册与换图清理、手动触发 build 失败路径、8 件装备耐久实战。更新到主机/测试服后需先复制整包并重开世界或重启服务器（`/reload` 不会注册新维度）；只改函数/标签时 `/reload` 即可。

## 2026-12-25 22:45:37（UTC+08:00）— 四玩法接入 FBO 式报名并修复评审问题

**上传时间：2026-12-25 22:45:37（UTC+08:00）**
**状态：已推送至 `origin/main`，并同步 `feature/fbo`。**

- **评审适配修复（2026-12-25，随本次上传）**：逐文件复核报名流程后补上以下回归，不改变普通入口和 mode1/mode2 分工。PUBB：`game/flow` 的全服“生存转冒险”只保留给 mode2，mode1 开报/备场不再误切未报名者；显式报名的玩家仍由 `plan/admit_player` 转为冒险并入列（报名即参赛，不因报名前是创造而变观众）。战桥/色盲派对：恢复“仅生存/冒险参赛”，`join` 拒绝创造/旁观；新增 `rims:signup/prune_ineligible`，报名后切成创造/旁观的人自动退出本玩法候场，join、报名倒计时每 tick、入场校验前都会剔除，不再占名额或被拉入场。色盲派对：mode1 入场前按 `cp_cfg` 的 `pvp` 设置 gamerule，不再永远沿用旧局残留值。天坑：对局运行中的 `pit:join` 只准主世界发起，并先幂等调用 `pit:session/activate` 再入场，修复 `/reload` 后中途加入有玩家但没有计时/侧栏的问题。战桥：分队递归上限从固定 70 改为 `max(100, br_cfg max_players)`，修复 100 人上限时第 71 人起无队标；`join/red|blue|auto|leave` 改为空闲或战桥自己的 mode1 报名/备场期间可预选/换队，mode2 直开准备与对局中拒绝；新增 `bridge:join/check_select` 统一守卫。
- **备份**：改动前已在同级目录建立完整备份 `F:\RIMSGameGit_backup_before_latest_20261225`（`git status` 当时干净，基于 `3c35cce` 前后工作区状态）；本批不使用破坏性操作改写备份。
- **范围**：为 PUBB、战桥、色盲派对、天坑补上 FBO 同形的报名/候场流程。FBO 与 SWON 的既有报名、大厅、钩子逻辑保持不动；PUBB 的 `pubb:game/run`、战桥/派对的 `start/test` 作为 mode2 直开/快速测试兼容路径保留（不使用报名，不拉未报名者；战桥/派对旧全员流程仅此路径）。
- **通用层**：新增 `rims:signup/*`（`load`、limits 计数、`join_player`、`join` 分发、`leave`/`leave_game`、`announce`、`tick`、`admit_check`、`consume`、`status`、`message`、`game_name`），仅一套候场标签 `rims_signup_pending` + `rims_signup_game` 归属分数；支持空闲预报名、统一主世界校验、重复/满员/跨玩法计划拒绝、点击报名/退出、倒计时整秒播报（`#last_sec` 去重）、到点人数校验不达标保留名单（`plan_reject` + `#abort_silent`），成功入场才消费本玩法 pending。保留名单不跨玩法混用；同一玩家共享候场同一时间保留一个当前归属。`rims:load`/`tick` 接入初始化和报名 tick 钩子调用（不新增常驻 tick 入口）。
- **开场计划**：`rims:plan` 的 mode1 钩子支持四个玩法；战桥报名与建桥并行（`parallel=1`），色盲派对先生成棋盘、就绪后才开始报名倒计时（`parallel=0`；生成期间可先 join 候场），天坑开报即 ready（不建场）并在到点达标时建场入场，PUBB 沿用并行建图/清场（`parallel=1`）。战桥/派对/天坑新增 `plan/enter`、`plan/abort` 等薄接线，复用原 `stop_impl`、`bridge:game/split|go`、`colorparty:player/join|round/first`、`pit:session/*`、`pit:player/enter`、`rims:signup/*`。四个玩法 mode1 入场只处理报名名单，正常入场流程不会清包、切模式、传送或给未报名者发队标；PUBB 开报/取消复用 `pubb:game/stop` 做旧局全局恢复（所有在线玩家的血量/属性、鞘翅/效果清理、场地疏散等既有行为），不等同于对未报名者完全零影响。各玩法 abort/stop 静默标记复位并保留通用候场名单。`probe:anomaly` 调整允许天坑 mode1 phase2..5 且 `pit_state=0` 的报名/备场状态，避免误报。
- **PUBB**：`pubb:start` 改为 mode1 60 秒报名（`cfg_lobby` 可配）；新增 `pubb:join`、`pubb:leave`，mode1 `admit_signup`、`build` 异步地图、`enter_signup` 到点按 `pubb_roster` 入场；保留 `pubb:game/run` mode2 直开与地图失败不强推；mode1 正常入场只处理报名者，未报名者不参与大厅清包/传送。`rims_cfg` 增补/复用 `min_players`（默认2）、`max_players`（默认100）、报名时长复用 `cfg_lobby`。开报/取消会执行 `pubb:game/stop` 的旧局全局恢复（回血、清鞘翅/效果、疏散等），测试时需把未报名者完全零影响与这一既有清理区分。
- **战桥**：`bridge:start` 为 mode1 60 秒报名（`lobby_time`, parallel=1 与建桥并行）；新增 `bridge:join`/`bridge:leave`，`bridge:join/red|blue` 仍可预选（报名后生效）；`bridge:plan/enter_signup` 只在到点后把报名者作为 `br_candidate` 分队、清包/切冒险/回等待区并 `go`，`plan/abort` 保留候场；`start/test` 走 mode2 旧全员测试（`#test` 跳过最少人数）；`br_cfg` 增补 `max_players`（默认100），复用 `min_players`（默认2）与 `lobby_time`（默认60）。
- **色盲派对**：`colorparty:start` 为 mode1 60 秒报名（`lobby_time`, `parallel=0`：先生成棋盘，就绪后再开始报名倒计时；生成期间可先 join 候场）；新增 `colorparty:join`/`colorparty:leave`；`plan/enter_signup` 到点按 `cp_joined` 名单准备/入场，`plan/abort|stop` 清理且保留候场；`start/test` 走 mode2 旧全员测试；`cp_cfg` 增补 `min_players`（默认2）、`max_players`（默认100），复用 `lobby_time`（默认60）。
- **天坑**：`pit:start` 改为管理员 mode1 60 秒报名（`signup_time`, parallel=1，默认不自动报名）；空闲 `pit:join` 传通用 `rims:signup/join_player` 候场，运行中 `pit:join` 仅主世界可中途加入，并先幂等 `pit:session/activate` 恢复计时/侧栏再进入战斗；`pit:leave` 先判断是否为本玩法候场（只退候场），否则仍执行原退出对局；`plan/enter_signup` 人数达标才 `session/begin` 并 `pit:player/enter` 只让名单玩家入场（消费 pending），`plan/abort` 保留名单并复位 silent；mode2 旧同步 build/enter 钩子保留为兼容。`pit_cfg` 增补 `signup_time`（默认60秒）、`min_players`（默认1，保留单人）、`max_players`（默认100）。
- **文档**：新增 `docs/报名流程.md`；更新 `README.md`、`docs/README.md`、`docs/玩法说明.md`、`docs/开场计划管理器.md`、`docs/天坑模式.md`、`docs/名称空间结构.md`、`docs/回归测试清单.md`。文档统一注明“静态检查通过，未实机验证”。
- **静态检查（评审修复后的最终代码）**：`python tools/check_pack.py .` 通过（2016 个函数、7103 条引用、505 条宏、1322 条 JSON 命令行）；`python tools/check_dimension_scope.py .` 通过（仅 9 条既有 WARN，无新增）；`python tools/check_loot.py .` 通过（仅既有 3 条容量 WARN）；`git diff --check` 通过。**未在 Minecraft 中实机验证任何报名/入场流程；上述修复为代码审查结论，仍待实机回归。**

## 2026-12-25 21:15:53（UTC+08:00）— FBO 并入 main

**上传时间：2026-12-25 21:15:53（UTC+08:00）**
**状态：已推送至 `origin/main`。**

- **并入范围**：将 `feature/fbo` 的 `33a35e7` 合入 `main`，带入 FBO 三模式与点击报名/模式菜单、地图接口与 MapGen、随机复活、饱和与末影螨清理、预置 Pit，以及此前登记在 `feature/fbo` 的修复和文档。公共层修复保留自 `main` 的 `7e099cd`。
- **分支同步**：`main` 快进到本次合并结果，`feature/fbo` 同步到同一提交。
- **验证**：`check_pack.py` 通过（1974 个函数、6984 条引用、505 条宏、1272 条 JSON 命令行）；`check_dimension_scope.py` 通过（既有 10 条 WARN）；`check_loot.py` 通过（既有 3 条容量 WARN）。尚未做本轮合并后的 Minecraft 实机整局回归。

## 2026-12-25 20:50:19（UTC+08:00）— 公共层修复

**上传时间：2026-12-25 20:50:19（UTC+08:00）**
**状态：已推送至 `origin/main`**

- **开场计划互斥**：`rims:plan/open` 改为先调用 `rims:plan/taken` 判定互斥，再写入计划槽；被其他对局拒绝时不再覆盖原 `plan_game`。受理钩子清掉 `plan_reject` 后改为检查 `plan_phase`，钩子自行释放计分板后不会继续进入备场。
- **天弃之子**：`final/tick` 只在计时从 1 归零时触发 `final/zone_lock`；平局与猎杀者结束的存活时间私信只发给参赛者本人，不再把 `@s` 计分板内容广播给所有人。
- **音乐**：`rims:music/stop` 同时撤销尚未到点的 `play_pending` 延迟任务并移除 `pending.id`，避免停歌后 4 tick 又被旧回调重新起歌。
- **公共 UI 侧栏**：新增 `rims:ui/load` 与 `rims:ui/sidebar/{acquire,apply,release,sync}` 所有权栈；`rims:load` 负责初始化，PUBB 的 `hud/setup` 注册默认侧栏，供各玩法接入时避免互相抢侧边栏。
- **探针**：互斥探针覆盖天弃之子的 1..6 状态区间。
- **静态检查工具**：`tools/check_pack.py` 支持校验函数标签引用及所有命名空间下的函数标签文件。
- **验证**：`check_pack.py` 通过（函数 1815，引用 6614，宏 496，JSON 行 1037）；`check_dimension_scope.py` 通过（仅保留既有的 10 条 WARN）；`check_loot.py` 通过（仅保留既有的 3 条容量 WARN）。未运行游戏内回归。

## 2026-12-25 20:44:23（UTC+08:00）— 预置Pit，FBO实机

**上传时间：2026-12-25 20:44:23（UTC+08:00）**

**状态：已推送至 `origin/feature/fbo`。**

- **已合入的上游改动**：以 `dac6339` 为准。FBO 报名、备场清场和 ministerstart 通过 `fbo:plan/*` 接入 `rims:plan`；清场改为 `arena/wipe_start|wipe_step|wipe_step_one|wipe_cancel` 每 tick 推进 28 层；建图要求 `#build_ok=1`；新增 `fbo:on_reload` 和侧栏所有权辅助函数。具体实现与接口见最新 FBO 文档。
- **保留的本地修复**：`rims:plan/open` 先做互斥检查再写入计划槽；`fbo:stop` 先取消自己的在途计划，对局中不再无条件按 `plan_game` 释放槽位；`probe:anomaly` 补齐 FBO 检查并对齐 SWON 范围 1..6；音乐与 SWON 收尾修复仍保留。FBO 旧报名函数仅保留为兼容入口，不再驱动最新 `rims:plan` 流程。
- **天坑接入 `rims:plan`（2026-12-25）**：`pit:start` / `pit:join` 空闲时只写 `req_*` 并提交 `rims:plan/open`，经 `pit:plan/build` 同步建场并 `ready`，由 `pit:plan/enter` 入场；`admit`、倒计时与等场地复用 `rims:plan/nop`。计划互斥表、钩子表、状态文案与 `probe:anomaly` 增加天坑（game=6）；运行中的 `pit:start` 仍直接恢复服务/加入，不重复占计划。开局、加入、恢复共用 `pit:session/activate`，停止与计划取消共用 `pit:session/stop`。**仅静态检查通过，尚未在 Minecraft 实机验证。**
- **天坑单人退出（2026-12-25）**：新增 `/function pit:leave`，只对带 `pit_player` 标签的参赛玩家生效，复用 `pit:player/exit` 清理个人会话状态并回主世界；不结束天坑会话、不释放计划槽、不影响其他玩家，持久战绩保留。未参赛玩家只收到提示；`pit:help` 与天坑/命令文档已同步。**仅静态检查通过，尚未在 Minecraft 实机验证。**
- **天坑初始装备说明文档（2026-12-25）**：新增 [天坑初始装备说明](天坑初始装备说明.md)，列明铁剑、弓、整套铁甲、32 支箭及逐项附魔，说明入场/重发/清空时机、基础效果、修改入口和实机检查要点；不改玩法代码，并在天坑模式与文档索引中添加入口。
- **天坑空场自动结束（2026-12-25，主动退出即时检查）**：新增 `pit:session/check_empty` 统一检查 `pit:arena` 维度内是否还有在线 `pit_player`，用 `distance` 限定维度；空场复用统一 `pit:stop` 收尾。玩家主动 `pit:leave` 清完自身后立即调用检查，最后一人退出当次即结束；原版数据包不能直接监听断线，断线由 `pit:tick` 通过独立的 `#scan_t pit_tmp` 每 100 tick（5 秒）调用同一检查兜底（不再每 tick 扫描玩家），最迟约 5 秒收尾。仍有人在场时单人退出不影响对局；离线玩家的遗留标签与位置仍受原有 `pit:stop` 只处理在线玩家的边界限制。天坑模式、初始装备说明、README 与 `pit:help` 已同步；`python tools/check_pack.py .` 通过（1974 个函数、6996 条引用、505 条 macro、1272 条 JSON 命令行），`git diff --check` 通过。**仅静态检查通过，尚未在 Minecraft 实机验证。**
- **天坑审查修复（2026-12-25）**：`pit:session/begin`、`pit:session/stop`、`pit:session/tick` 中清理实体/掉落物/经验球的 `@e` 选择器补 `distance=0..`，与 `pit:arena` 执行维度绑定，避免开局、结束及每 10 tick 清理时误伤其他维度。`pit:reward/kill` 开头 `advancement revoke @s only pit:on_kill`，确保每次击杀都会重新触发奖励；并限定击杀者在 `pit:arena` 内。`tools/check_dimension_scope.py` 加入 `pit:arena` 和天坑回归断言，CI 继续覆盖此类问题。**仍仅静态检查，未实机验证。**
- **并入 main 跨维度修复（2026-12-25）**：合并 `7f84df5`（收紧跨维度选择器作用域并补回归检查），带入 PUBB/SWON/Bridge/Colorparty 的选择器修复、`tools/check_dimension_scope.py`、CI 与 `docs/issues`。仅 `docs/CHANGELOG.md` 顶部登记发生冲突，按两侧条目并存解决。
- **仍保留的本地功能**：FBO 三模式报名、分模式计分/复活、地图接口与 MapGen、装备/回城/侧栏及截图中的既有修复；本地文档已按 `dac6339` 的实际接口修订。
- 离线检查（2026-12-25 修复天坑并合并 `7f84df5` 后）：`python tools/check_pack.py .` 通过（1974 个函数、6984 条引用、505 条 macro、1272 条 JSON 命令行）；`python tools/check_dimension_scope.py .` 通过（保留上游 10 条既有 WARN，天坑清理与击杀奖励断言通过）；`git diff --check` 通过。**未在 Minecraft 实机验证合并后的完整流程，也未同步到存档。**

## 2026-12-24 23:08:37（UTC+08:00）— 合并 main 战利品表重构与文档更新

**上传时间：2026-12-24 23:08:37（UTC+08:00）**

- 将 `origin/main` 的 `350dc16`（同步 Vellow 修复后的文档）与 `8eccbdd`（PUBB 战利品表逐抽升档重构）合并进 `feature/fbo`；两个上游提交的内容见其原变更记录，FBO 文件没有随本次合并改动。
- 合并提交 `d9686c3` 无冲突；`python tools/check_pack.py` 通过：1908 个函数、6851 条引用、1176 条 JSON 命令行。

## 2026-12-24 21:33:57（UTC+08:00）— 开场计划拒绝后释放修复

**上传时间：2026-12-24 21:33:57（UTC+08:00）**

- 修复 `rims:plan/open` 的受理钩子拒绝后仍继续备场的问题：`rims:plan/free` 会同时清零 `plan_reject`，旧代码随后再用 `plan_reject == 1` 决定是否 `return` 永远为假，导致人数不足的请求也落入 `rims:plan/hook/build` 并把 `plan_phase` 设为 2，占住本玩法计划槽直到备场超时。现在释放后改为检查 `plan_phase` 是否仍为 1，拒绝或钩子自行释放都会立即结束受理。26.3 隔离服实测：`bridge:start` 与 `colorparty:start` 人数不足后 `plan_phase` 立即回 0，连续重试不再出现“已有一场开场计划”；`pubb:start` 仍正常进入阶段 3（倒计时）。

### 2026-12-24 · 跨维度选择器安全修复（版本不变，未升版）

- **根因实证**：隔离 26.3 服务端 marker 计分探针确认，裸 `@a/@e` 即使位于 `execute in <维度>` / `execute in … run execute as @e` 内仍跨所有已加载维度；选择器加 `distance=0..` 才锁定执行维度。此前 `rims:tick` 的“选择器是维度作用域”注释不成立，已修正。
- **PUBB**：`ext/tick` 由每种实体四条维度分支收敛为一条，修复弹道/陷阱每 tick 跑四次的 4 倍速（20t 布防恢复正常）；`death/tick` 只处理 arena 内 `alive`；`death/drop` 28 处最近尸体物品查找、`killfeed/attack` 两处最近受伤者、`itemkiller` 清掉落物全部加 `distance=0..`。
- **战桥**：`tick` 的 `br_spec` 发放与 `game/late_join` 加 `distance=0..`，不再自动拉场外玩家观战/补队（主世界新进服者保持原状）；原因适配 `cause_*` 限定 `bridge:arena`，`attack` 候选加距离。
- **天弃之子**：`game/start`、`arena/done` 清掉落物，`carnival/end` 清滞留云雾，`lava/rise` 既有物品标记/转换物清理，`hot_potato/end` 山芋星清理，以及灾害收尾按 `swon_participant` 清效果/属性/队伍均加 `distance=0..`，不再误删其他维度掉落物或动到场外报名失败者。
- **探针/派对**：`probe:pubb` / `probe:anomaly` 圈心检查真正限定 arena；色盲派对五处固定场地音效听众限定 arena。
- **仍需决策**：PUBB/战桥/色盲派对无显式报名、自动把全服生存/冒险者当参赛者（含 PUBB 大厅清末影箱，原审计 P0#1）属产品/架构问题，未在本轮硬改，见 `docs/issues/ISSUE-001…`；另立 gamerule 原值恢复与战利品容量两 issue。
- **检查**：新增 `tools/check_dimension_scope.py` 与 GitHub Actions；`check_pack.py` exit 0（函数 1810，引用 6607，宏 491，JSON 1037），`check_dimension_scope.py` exit 0（保留 ISSUE-001 的 10 条 WARN），`check_loot.py` exit 0（原容量 WARN）。详见 `docs/修复报告_跨维度选择器_2026-12-24.md`；尚未做真人整局回归。

## 0.9.1 — 2026-12-23 · PUBB 修复、异色食物直取与扩展物品

> 版本串已同步：`pack.mcmeta`、`rims:load` 聊天栏、`pubb:help`、`trace:probe` 均为 **0.9.1**。本版把 0.9.0 之后积累的 2026-12-18／12-19／12-23 各批改动一并定版归档；2026-12-24 用户确认当时全部测试通过，随后复核并补修外部 issue 的吸收伤害追溯。各行证据见 [回归测试清单](回归测试清单.md)、[实现与验收记录](PUBB扩展物品_实现与验收.md) 与 [外部 issue 复核](archive/history/外部issue复核_2026-12-24.md)；用户确认是汇总，复核后补入的 trace 分支不在那次实机汇总内。

### 2026-12-24 · PUBB 战利品表结构重构（版本不变）

- **最终状态与口径**：合并 Vellow 修复后的后续改动已提交并推送到 `origin/main`，**版本串仍是 0.9.1，未升版**；`data/` 已同步 Shrimp and Ryu 的 live，SHA-256 核对 repo／live 各 **2540** 文件全同。本节是用户最终澄清「逐池逐次抽取独立升档」后的最终实现，**不是整箱只定一个最终档**；早先 promote 函数、整箱 draw 表和旧验证快照均已被本轮取代、删除或停止作为现行证据。完整修改指南与边界见 [PUBB 战利品表重构：实现与验收](archive/history/PUBB战利品表重构_实现与验收.md)。
- **源数据与结构**：`loot_source/pubb/` 的 50 个 JSON 经 `tools/build_loot.py` 生成 **286** 张原生静态表（原 266 + 20 张逐抽路由），固定顺序和格式、可复现。四档 `rare`／`epic`／`legendary`／不升档的 `carepackage`，十个语义类别 `weapon`／`armor`／`tool`／`tactic`／`material`／`block`／`food`／`ammo`／`potion`／`artifact`；`legacy` 是空投外特殊神器的青色物品稀有度，不是抽取档。`bonus` 中继、数字 `pN` 池与旧独立异色食物随机旁路已退役；各类 rolls、权重、空权在 `tiers/<档>.json`，候选在 `offers/<档>/<类别>.json`，改动入口详见验收文档。物品本体仍保留在 `artifact`／`food`／`item`／`tainted`。
- **逐抽升档规则**：`draw/rare` 与 `draw/epic` 沿用 `tier` 同档的 rolls（25／29）、十类别权重与 empty；类别选中后只通过 `pubb:roll/<起始档>/<同类别>` 的独立档位门，目标为该类别在本档或更高档的 offer。每个 rare 路由为 rare:epic:legendary 权重 **90／9／1**，每个 epic 路由为 **9／1**；只有 rare 起始的那一次 roll 可先 10% 升 epic 再 10% 升 legendary，个次独立。legendary 固定，carepackage 完全无升档。`loot_source/pubb/upgrade.json` 的 1/10 驱动生成与整数归一，20 张路由逐张静态核对。
- **发箱与兼容**：默认起始阈值仍为可调 `cfg_tier1=60`、`cfg_tier2=90`（6:3:1），保留其它预设；`pubb:loot/place`／`fallback` 只判起始档，挂 `pubb:draw/*`，箱色、名字、`lt_*` 标签只标起始档，不预测或冒充整箱最终档。`loot/test` 同样用 draw；`promote_rare`／`promote_epic` 已从 repo 与 live 删除，不再有函数或菜单文案把整箱升档。四个旧 PUBB 根、三个 `opencase` 根一层转发 draw；原 163 张旧拷贝删去；7 个现用结构 NBT（endfield、iceground、kindom、mountain、pond、sand、snowdin）已迁至 `pubb:draw/*`，已生成存档区块的 `.mca` 未逐区块扫描。**SWON 保持原样**：`swon:arena/loot_loop` 按 10:5:2 直接挂不升档的 `pubb:tier/rare|epic|legendary`，不许改走 draw。
- **提示与数量（继承的最终修正）**：每条直接物品 offer 在原有 Lore 之后写两行独立印章：稀有度行加粗非斜体，类别行常规非斜体，各用本表颜色；rare 淡蓝 `#55FFFF`、epic 紫 `#C86BFF`、legendary 橙 `#FFAA00`，神器红、遗物青，空投普通物品与赠礼只标类别。源抽取不再剥掉 `minecraft:set_count`；从重构前原表恢复 **642 条显式 set_count**（1769 条直接物品 offer），拆数量规格后 offer entry **1966**（含 197 条 tint 引用），modifier 顺序、本体和组件保留。`stamp()` 生成两行、`check_loot.py` 逐条核对并拒绝旧合并单行。
- **异色与赠礼不改规则**：普通三档材料每件 9/10 原物、1/10 异色；食物每件 27/30 原物、迅食／丰食／奇食各 1/30，先原物再逐件判变，件数不变；旧独立异色食物随机旁路不再入池，直接给成品 function 保留。空投普通 8 抽后追加赠礼：四族无放回选 2 或 3 族、每族等权选一变体给 1～2 件，不走普通 10% 异色。197 条 tint 配方、79 条赠礼项、4 族、10 组合静态已核。
- **最终静态检查**：`build_loot.py --check` exit 0（`loot source OK: 286 generated tables match source`）；`check_loot.py` exit 0：owned_generated **286**、tables **463**、refs／graph_edges **385**、max_depth 6、inbound0 153、offer_entries **1966**、tint_recipes **197**、draw_gates 4、**roll_routes 20**、gift_variants 79／families 4／combinations 10／entries_checked 79；三条容量 WARN 保留。`check_pack.py` 对 repo 与 live 均 exit 0：**1810 函数、6619 引用、491 宏行、1037 JSON 命令行**。总数据文件 repo／live 各 2540。
- **最终隔离 26.3 服务端验证**：隔离服真实 `/reload`、无加载错误；出货解析 Item NBT 的两行 Lore 印章共 **452 次**（draw rare190／epic140／legendary32／carepackage12，另 raw tier rare28／epic28／legendary22），**ERRORS 0**。draw/rare 的 190 箱有 143 箱同箱出现多种普通稀有度（130 箱 epic+rare、4 箱 legendary+rare、9 箱三者都有；另有 47 箱只有 rare）；draw/epic 的 140 箱有 113 箱 epic+legendary、27 箱仅 epic；draw/legendary 32 箱仅 legendary。三次 raw tier 各自仅见本档或特殊印章。**证明实际可加载、逐次可混档、raw 档不被升级污染，不是分布比例拟合**；精确比例由静态权重确认，实体堆叠计数只作描述、不拿来证明概率。测试物品 finally 清、清理时发现旧长连接问题后改为每批重连重试，最终采样 exit 成功并打印 `ROLL_PROMOTION_RUNTIME_OK`。测试服保存后停止，未做最终真人客户端整局回归。
- **同步与保留边界**：同步前 repo2540／live2522，仅 repo 有 20 张新 roll 表，仅 live 有已删的 2 个 promote 函数，不同恰 8 文件（draw rare/epic、place、fallback、test、cfg/loot_menu、cfg/menu_info、help/opencase）；只镜像 `data/` 后缺失／多余／不同均为 0。`check_loot.py` 的容量 WARN 仍是已知边界：全抽到不可堆叠汤类时三档理论槽上界 rare 50、epic 116、legendary 120，可能超过潜影盒 27 格而由原版溢出掉落；赠礼最坏 6 槽，未改 rolls 或回收规则，待讨论。

### 2026-12-24 · main 并入 Vellow 的 5 个上游修复（版本不变）

- **合并口径**：本地 `main` 从 `c700240` 快进到 `origin/main` 的 `de86050`，纳入 Vellow 的 5 个提交；`pack.mcmeta` 与各处版本串保持 **0.9.1**，没有升新版本、没有移动旧的 `v0.9.1` tag。合入只通过版本库完成，未改 live 存档；本次验证为静态。这次并入晚于本版先前的用户验收，不能把上游 5 个提交当作用户已实机确认。
- **SWON 烫手山芋**（`818345b`）：补全副手、光标和合成格里的持有判定，并清理残留持有状态，避免只看主手或留下旧持有者。
- **迅食物品效果**（`573a347`）：补全迅食紫颂果与迅食蜂蜜瓶的 `on_consume_effects`；`opencase` 里的迅食金苹果也同步保留原版效果，旧箱子不再因此失效。
- **追踪指针**（`19f3057`、`1c15bc1`）：修满背包时静默吞物品、指向不更新及掉落宏缺参；补同一 tick 内换手／丢弃可复制的问题，并清掉 pending 占位体残留。
- **盘丝火箭筒**（`de86050`）：直接命中实体时也触发织网，并同步物品描述，不再只在方块命中时生效。
- **并入后静态快照**：`python tools/check_pack.py .` 通过（exit 0）：函数 **1810**、被检查引用 **6619**、宏行 **491**、JSON 命令行 **1036**。函数数从 1805 到 1810 对应上游新增的追踪指针等函数；本轮没有重跑完整实机回归。当前结构与 `opencase` 只剩 4 张差异见 [名称空间结构](名称空间结构.md)。

### PUBB 五项修复

- **投掷方向（可投掷火焰弹、无限风弹）**：`rims:util/get_direction_vector` 改为在眼睛处取起点和前视 1 格的终点 marker 坐标差，不再用脚底玩家 `Pos` 与 marker 做差；旧 `/2.mcfunction` helper 删除。潜行姿势下初速方向与视线一致。
- **仅剩 1 人的胜利结算**：`pubb:game/check` 的存活 1 人分支不再要求 `#match_live==1` 或 `timer>=200`；`state` 4 起（包括 prepare、restricting area）即可进入 `game/win`。state 3 的空投尚未开赛不触发，原多人门槛及 0 人平局分支保留。
- **无限船不消失**：无限恢复不再让所有物品共用 `inf_last`。`pubb:infinite/tick` 改按已注册的独立状态 `inf_bucket`、`inf_milk`、`inf_wind`、`inf_boat`、`inf_block`、`inf_ladder`、`inf_web` 各自运行，避免船的恢复窗口被随后使用的其他无限物品覆盖。
- **【无限】副手防吞多给 1 个**：`pubb:infinite/tick` 先判定原先副手是否有物并只在该情况下 `give`，之后才对原副手空的情况 `restore_off`；主手空时优先补主手并跳过副手分支。修复副手吃完后旧顺序把主手也给成物品、实际多出 1 个的问题。
- **迅食·金苹果的药水效果**：`pubb:loot_table/medium/p6.json` 与 `rich/p6.json` 的迅食金苹果覆盖 `minecraft:consumable` 时补回 `on_consume_effects.apply_effects`：生命恢复 100 tick、II 级，伤害吸收 2400 tick、I 级，不再只吃食物而丢失原版金苹果效果。

### 异色食物直接获取

- 为 21 种基础食物 × 迅食／丰食／奇食三态共 **63 种**异色食物补齐独立 `pubb:loot_table/food/<slug>.json` 与 `pubb:give/food/<slug>.mcfunction`；slug 使用 `quick_`、`hearty_`、`odd_` 前缀。每条 function 直接 `loot give` 对应表。
- 新表沿用原对应食物的基础物品及完整组件（迅食金苹果的药水效果、形态附魔等保留），但移除原随机堆叠数，**每次直接给 1 件**。
- 新增 `/function pubb:give/food_list` 可点击菜单：每种一行九个、共七行；`/function pubb:give/list` 只追加「异色食物 · 迅食/丰食/奇食」入口。获取方式为“给成品”而不是再从随机池抽取。

### PUBB 扩展物品系统（已落盘）

- 新增 **7 种火箭筒、4 种陷阱、6 件背包干扰工具**，由 `/function pubb:give/ext_menu` 获取；也挂了 `pubb:load` → `pubb:ext/load` 和 `pubb:tick` → `pubb:ext/tick`。设计依据是已确认的 [PUBB 扩展物品设计案 v0.1](PUBB扩展物品_设计案.md)；落盘值、验证与仍待拍板边界以 [实现与验收记录](PUBB扩展物品_实现与验收.md) 为准。
- 七火箭从铁拳同款装填态弩起步，共用自定义 `item_display` 视觉弹头、逐 tick 子步碰撞和 owner 排除，不是原版火球／雪球／末影珍珠实体。最终每 tick 速度：EMT 0.75、震爆 0.85、净化／盘丝／冲击／集束 1.00、传送 3.0 格，统一存活 600 tick（30 秒）。七种展示物分别是海晶砂粒、烈焰粉、下界之星、蜘蛛网、橙色染料、紫水晶碎片、雪球，尺寸 1.35、彩色 dust 轨迹每 tick 3 粒；净化早先的 `fire_charge` 过渡已由下界之星取代。
- 四陷阱由丢出的自定义掉落物部署：地雷（红染料，末影水晶引爆）、陷坑（绿染料，7×6×7 清挖并铺滴水石锥）、迟滞陷阱（黑染料，黑暗／失明／挖掘疲劳／反胃 42 秒）、显形陷阱（白染料，只由隐身玩家触发，发光和缓慢 I 40 秒）；设置者按投出者 UUID 豁免，并只有设置者显示带正式陷阱名的 bossbar。
- 六干扰工具走普通工具池：污染之剑、侵蚀、整理大师、除你武器（`minecraft:breeze_rod` 暂映射）、麒麟弓、腐化。污染之剑／侵蚀／整理大师／除你武器／腐化均为 `unbreakable:{}` 无限耐久；六件里仅麒麟弓保留原版 `max_damage=8` 并按使用消耗。除你武器只在有效命中玩家后清空攻击者主手，并清目标主副手一次。整理大师在背包与快捷栏共 36 格内随机做 12 次槽位交换，不丢、不复制、不改组件。侵蚀、腐化每次有效命中只随机处理 36 格（主背包 27＋快捷栏 9）中 1 个非空槽的 1 件，剩余堆叠及其组件保留。按实机反馈修正的 EMT 41 槽、36 格侵蚀／腐化与整理清理链路，以及真实 26.3 在线玩家回归，见验收记录的末节。
- 战利品接入：普通工具池 `poor/medium/rich/p2.json` 中七火箭与原铁拳八等分原铁拳权重，四陷阱各为该档普通工具平均权重×25%，六干扰各×4%；空投 `care_package.json` 六干扰各权重 4（池总权 724）。具体权重大表与各档占比在实现记录中。17 件新物品已配正式中英双语名称／Lore。
- 用户确认：2026-12-24 回复「全部测试通过」，确认当时 0.9.1 的 PUBB 修复、食物、火箭、陷阱、背包干扰与耐久等实机回归；该确认未逐项附日志／截图。部分半径、概率、自伤、卸载、视觉 ID 映射仍按记录为临时默认，用户全测通过不等于这些设计细节已被最终定案。

### 文档

- 新增 [PUBB 扩展物品设计案](PUBB扩展物品_设计案.md) 归档确认稿，原下载路径不再作为仓库入口；实现记录把落盘数据与尚未确认的边界分开。
- 重整 [文档索引](README.md) 为现行参考／玩法资料／测试与发布／日期历史快照，并校正根 README 的版本、当前目录计数、四项玩法与 PUBB 物品获取入口。
- [名称空间结构](名称空间结构.md) 更新 12-23 的真实计数、`swon`／`trace`／`rims`／`probe` 的当前定位和四玩法探针；明确 `opencase` 已是旧结构兼容快照（163 张，不再与 243 张的 `pubb` 镜像），新改动只写 `pubb`。
- [回归测试清单](回归测试清单.md) 补本批 PUBB 五项、异色食物、扩展物品专项；2026-12-24 按用户汇总确认更新各行的证据列，并注明验收后的吸收-only 补修未计入该次实测。

### 0.9.1 发布构建验证快照（2026-12-24，合并 Vellow 前）

- **用户验收**：用户回复「全部测试通过」，确认当时 0.9.1 的实机回归；这是汇总确认，未附逐项截图或日志。验收前已做的静态检查、隔离 26.3 服务端动态冒烟与真实在线玩家背包回归保留在 [实现与验收记录](PUBB扩展物品_实现与验收.md)。
- **发布构建静态校验**：`python tools/check_pack.py .` **通过**（exit 0）：函数 1805、被检查引用 6611、宏行 452、JSON 命令行 1036，未发现函数引用／宏规则／JSON 解析问题；仓库与 live 的 data 文件逐个 SHA-256 一致。这是 `c700240` 发布构建／并入 Vellow 前的数字，当前 main 数字见上节。
- **外部 issue 复核**：v0.8.0 说明的 carve 右边界与 trace 吸收-only 漏结算都属实；前者本轮之前已在工作树等效修好，后者在 `trace:flush` 补了安全分支。另有 240 个位置边界与 4 组合调用次数的条件模拟，详见 [外部 issue 复核](archive/history/外部issue复核_2026-12-24.md)。补入时用户的全测汇总已发生，因此它不冒充那次实机验收。
- 精确文件、日志与验证边界见 [PUBB 扩展物品·实现与验收](PUBB扩展物品_实现与验收.md) 和 [外部 issue 复核](archive/history/外部issue复核_2026-12-24.md)。

### 2026-12-19 · 审计修复：SWON 灾害 / 开场计划器 / PUBB 死斗地板

> 本批只做了静态校验，未启动游戏实跑。

#### SWON：可配置化
- 新增 `cfg_transition`（`swon_cfg`，默认 10，菜单 ±1，范围 1..120）：落地后的预备倒计时与阶段间转场都读它；初始/后续 `#timer`、worldborder 过渡时长、进度条上限和 UI 文案全部同步。老存档在 `swon:load` 自动补 10。
- 修复「竞技条款概率」一直是摆设：`disaster/plan/competitive` 原来写死 `random 0..1` 五五开，现在按 `cfg_medium`（百分比 1..100）决定条款或附加刑（默认 50 与原行为一致；0=必出附加刑，100=必出条款）。`cfg_small`（标准条款）与街机三类概率本来就生效，未改。`cfg_extra` 从未被读取，已从 `cfg/dump` 摘要移除（旧值不再显示，免得误以为可调）。

#### SWON：灾害条目修复（静态审计确认）
- **灭绝**：`player/assign_id` 现在同时写 `@s swon_id`（此前只写 trace_id，`item_used/item_consumed/deferred_clear` 的 `scoreboard players get @s swon_id` 恒失败，`used_item.id` 缺参 → 记录/清物整条链不工作）。`used_on_block` 原本就不依赖 id。
- **兴奋剂**：`effects/clause/stimulant/start` 开局清 `swon_hurt`，不再让本局早些时候受过伤的人一激活就永久吃迟缓 II。`swon_hurt` 仍是「本条款激活期间受过伤」的永久标记（设计如此）。
- **迭代**：抽到已经 active 的重复主刑时，`activate/iteration_entry` 早退前先把 `current` 还原成 `iteration.parent`，不会再把重复主刑错追加进 active（原先会导致双份 tick/结束/HUD）。
- **结束残留**：`add/blind`、`add/famine`、`add/frail`、`clause/tough` 的 `end` 分别 `effect clear` blindness/darkness、hunger、slowness、resistance（tick 每次给的是 2 秒效果，原先结束后还会残留约 2 秒）。
- **手动计划**：`activate/prepare` 给缺省 `name_en` 补 id 兜底，手写 `manual.entries` 只填 id/cat/tier/expires 时标题宏不再缺参。
- **UI**：「无灾害」行原先 set 完立刻 reset，永远看不到；删掉最后一条 reset。
- 仍**未实现**（记录在案，未擅自改玩法）：猎杀者的「胜利目标改为击杀其他所有人」只做了剑/标签/自愈，胜负仍只走最后存活；设计案里的这一条需要独立设计后再造。

#### 开场计划器（rims:plan）
- **同 tick 多跑一阶段**：`plan/tick` 在 `tick_prepare` 把 phase 推到 3 后，同一函数的 `if plan_phase matches 3 → tick_countdown` 会立刻再执行，把刚设的 60 tick 多减 1（战桥/派对只有 59 tick；40/20 的「2/1」提示也被同一 tick 的两处调用各弹一遍）。现在 tick 开头快照 `#tick_phase rims_plan`，只按快照分派。
- **swon:stop 取消备场**：`swon:start`（mode 2）在 admit 到 enter 之间 `#state` 还是 0，`swon:game/stop` 直接 return、只 `plan/release` 会留下建图 schedule / UI。现在若自己的 plan 在 phase 1..5 先走 `rims:plan/cancel`（abort → swon:lobby/cancel）再 return。
- **色盲派对把创造当玩家**：`start_impl` 与 `game/prepare` 的 `gamemode=!spectator` 改成 survival / adventure 两条（对齐 PUBB / 战桥）；创造管理员不再被清包、切冒险、拉进场。
- **regen_floor=0 的空棋盘**：`colorparty:stop_impl` 清掉 y200 棋盘却留着 `#ready cp_tmp 1`，下一局 `start_build` 会认出「现成场地」直接开局。现在 stop 同时把 `#ready` 置 0。
- SWON 建图令牌：`arena/build` 写 `mg_gen_pending swon_map = mg_gen swon_map`，`arena/done` 先比令牌再宣布就绪；`arena/build` / `lobby/cancel` 补 `schedule clear swon:arena/build`，避免 finish 排的旧重建在取消后又跑一轮。
- 另修两个会在下一局复现的旧账：`colorparty:stop_impl` 的 #ready（上条）、`swon:stop` 的途中取消（上条）。
- **等场地 2 分钟兜底**：`tick_prepare` 的 2400t 超时在并行模式下走不到（倒计时先归零进阶段 5，SWON 的 hold_max=0 就永久卡住）。`tick_hold` 补同样的超时取消（`plan_hold_stop=1` 的建图失败仍按原约定停等管理员，不自动取消）。

#### 四个玩法流程统一：给战桥 / 色盲派对补上 PUBB 同款大厅等待
此前只有 PUBB 与 SWON 报名大厅有「大厅等待」，战桥 / 派对是建完场直接 3 秒倒数（`req_ticks=60`、`parallel=0`）。现在：
- `bridge:start` / `colorparty:start` 改用各自的 `lobby_time` 配置（`br_cfg` / `cp_cfg`，默认 60 秒，= PUBB `cfg_lobby` 默认 60）：`req_ticks = lobby_time × 20`、`req_hold_max = 400`。
- 受理钩子里把参赛者送回主世界等待区 `-361 92 -307`、清背包/鞘翅/末影箱/效果、切冒险（战桥 `bridge:plan/lobby|clear`；派对并入 `colorparty:game/prepare` 与 `player/join`）。派对倒计时开始不再把人先传送进棋盘，改由入场 `round/first → player/tp_random` 完成（`execute in colorparty:arena` 上下文照旧）。
- 战桥新增 `bridge:plan/countdown_start`（场地就绪 + 大厅曲）与 `bridge:plan/hold`，派对新增 `colorparty:plan/hold`；`rims:plan/load` 的 hooks 表同步（countdown_start 不再 nop）。
- `bridge:game/countdown_tick` / `colorparty:game/countdown_tick` 与派对 bossbar（`ui/update` 的 state 2 max 改读 `plan_ticks`）改为显示「大厅等待 · 剩余 N 秒」，60/40/20 tick 时 3/2/1。旧的无计划自走路径保留。
- 仍保留的差异：战桥/派对 `req_parallel=0`（先备场就绪，再开始大厅倒计时），PUBB/SWON 是不依赖 `parallel=1` 的并行；本轮只补大厅等待，不把并行策略硬改。

#### PUBB DEATHMATCH：岩浆上涌 → 地板掏空为空气（40t 一层）+ 虚空淘汰
- 删除 `pubb:final/lava_start|lava_step|lava_fill`，新增 `air_start|air_step|air_fill`：仍从 y=65 起、圈心 X/Z ±1（3×3）逐层，但填充物换成 `minecraft:air`，间隔 60t → **40t（2 秒）**；范围、起点、y 上限 319 不变。`final/start` 改调 `air_start`；`game/stop`、`game/stop_zone` 的 schedule clear 同步改 `pubb:final/air_step`。
- 新增 tick 检查（`pubb:game/check`，只在 state 7 DEATHMATCH 且 `tag=swon_alive`→PUBB 的 `tag=alive`）：每 tick 用 `Pos[1]*100` 写 `@s rims_py`（复用已有 objective；flow 后段马上会用正常整数 y 覆盖它，因此尸体箱/溯源不受影响），`≤ -6900`（= `min_y -64` 以下 5 层，y ≤ -69）立刻 `pubb:game/eliminate`——直接淘汰，不经过「时不我待」/尸体箱。

#### 验证
- `python tools/check_pack.py _rims_repo` 通过（函数引用 / 宏规则 / 内联 JSON；未覆盖运行时状态机与计分板语义）。
- 本轮改动未在游戏内实跑；重点复核：SWON 转场配置、竞技概率边界 0/100、灭绝/兴奋剂/迭代、战桥/派对 60 秒大厅、死亡 PvP 终局空气层与虚空淘汰。`docs/回归测试清单.md` 已加条目。



### 2026-12-19 · SWON 灾害条目完善（第二批）

> 同上一批，未实跑。

#### 实现有误 / 遗漏（已修）
- **归因串位**：`tick_entry_go` 现在在每次事件 tick 前写 `swon:trace cause/env`（该事件自己的 `name lvl`）；`tick_entry` 在该 tick 后立刻对 `tag=trace_on` 执行 `trace:flush`，让 trace 用正确原因结算，不再等下一 tick 被后一个 add/clause 覆盖。同步直接伤害（酸雨/干旱/死星/周期伤害……）现在各自归到自己的灾名。
- **洪/熔岩无视边界**：`disaster/bounds` 统一由 `#border_target` 算 [min,max]（D 奇数偶数都按中心 119.5：min=120−ceil(D/2), max=min+D−1；D=239→0..238，D=32→104..135）。`random_point`、`fissure_point`、死星 `scan_start`、飓风 `tick` 全部改用；洪水/熔岩四层 fill 改为按边界 `fill_*_area`（原写死 0..239 会把圈外继续灌/毁）。
- **边界坐标差 1**：旧公式用 `#120` 当中心，D=239 得 1..239（漏 0、把 239 算进圈外）；现统一中心 119.5 / 上述 formula。`hurricane/start` 的 120,120 改 119.5,119.5。
- **熔岩够不到地面**：默认 `#swon_lava_base` 65 → **85**（旧存盘 65/-64 在 load 自动迁移）；默认 60 秒阶段可从 85 到 116，约第 44 秒开始盖住 106/107 地面（65 起只到 95，整阶段无威胁）。仍每 2 秒 +1、阈值可改 `#swon_lava_base`。
- **转场入夜写死 85/tick**：现在按 `17000 / (cfg_transition×20)` 均摊（day 1000 → midnight 18000），1..120 秒转场都正确；`phase/night_add` 为宏。
- **冰雹没动**（复核后不是 bug）：`positioned over` 锚点上方 1 格，现有 fill 是在顶面铺冰再铺雪，符合「霜冻地面」；不是悬空高 1 格。
- **狂欢节药水云**：`carnival/end` 只 kill `swon_carnival_drop`，但滞留药水落地生成的 `area_effect_cloud` 不继承抛射物 Tags，会残留约 600t 跨阶段；end 加 `execute in swon:arena run kill @e[type=minecraft:area_effect_cloud]`。
- **死灵契约返场状态**：`player/revive_candidate` 清 `swon_hurt/swon_hit/swon_att/ab_cd`、去 `swon_hit_recv`，并立刻 `trace:flush`（否则死亡时设的 `swon_hurt=1` 会让同场兴奋剂只给缓慢、换心链接首击快照错）。
- **荆棘小数**：`retaliate` 把 `hit_damage_cent×0.01` 直接存 double（同换心链接），修 4.05→4.50 的小数位×10 错误。
- **烫手山芋持有者**：`tick` 每 tick 按真实背包重算 `swon_hot_carrier`（掉落/捡起/换手都会更新）；`end` 只炸 `swon_alive` 的持有者；`eliminate` 清持有者 tag（原先可被旁观者拿着 tag 在别处引爆）。
- **联盟队伍**：`alliance` 先用 `alliance_find` 遍历 `swon_t1..swon_t#next` 找攻击者当前所在队，沿用原队 id（不再固定用攻击者 trace_id 导致 B 邀 C 时把 A 甩了、还绕过 2 人上限）；`alliance_join` 人数只数 `tag=swon_alive` 的队员；`eliminate` 立刻 `team leave @s`（死灵早退也先离队，返场需重新邀请；和平协议 tick 会把 alive 重新拉回）。
- **终局选点仍用旧边界**：`final/wait_start` 收 7 时置 `#border_target=7`，`final/start` 收 3 时置 3（原停在 32，残留主刑在终局选错范围）。

#### 用户 2026-12-19 的决定 / 第三批实现
- **街机时长：保留现行实现**（主/附按 `cfg_x` 阶段到期；不改 999，不采用早期草案「整局持续」）。设计草案两行已同步修正。
- **预知者：从竞技模式条款池移除**：`choose_clause` 抽到 `clause/seer` 时调 `choose_clause_retry`（删掉刚 append 的最后一条→重抽），标准模式保留。
- **猎杀者：猎人死即结束，不转移**：`game/check_alive` 在 `active` 含 `add/hunter` 且没有 `tag=swon_hunter,tag=swon_alive` 时调新 `game/hunter_end`（标题「猎杀者已陨落」+ 存活时间 + `disaster/cleanup_all` + `game/finish`），优先于普通最后存活判胜；单人局仍走 solo。
- **气压紊乱**：只有当前**没有** `levitation` 效果的存活玩家才会被本次抽中的漂浮生效（`unless data entity @s active_effects[{id:...}]`），避免每秒重 roll 一直续时长；II/III 的 72%/93% 漂浮率回落到间歇。
- **尸潮/死灵节刷怪**：不再 `at 随机玩家 positioned ~5 ~15 ~5`（可能出圈/埋进实心）；改 `disaster/random_point`（收边界）→ `positioned x 319 z positioned over motion_blocking_no_leaves` 在地表召唤 `spawn_at`。`spawn_one/two/three` 重写。
- **干旱免疫覆盖“任意药水”**：`used_potion` advancement 新增 `using_item`（开始饮用 potion 即触发，不必等喝完）与 `item_used_on_block` 的 `location.all_of → match_tool` 条件（喷溅/滞留药水对块使用时触发）。**仍未覆盖**朝空气投掷的喷溅/滞留药水（原版没有合适的无副作用触发器；`effects_changed` 会被其他灾害效果干扰，未用）。

#### 仍未做 / 边界
- 同 tick 多事件或药水效果等异步伤害的完全 per-hit 归因：第一批已让同步伤害正确，异步（凋零/中毒等）仍会落到该 tick 最后活动事件的 cause。
- 换心链接同 tick 先治疗后受伤时 trace_hp 快照仍少算（trace 每 tick 才 flush — 事件内已 flush 后更少，但未单独做）。
- 其余按设计草案已知近似（地震随机破坏未逐一实现、灾名/预告等）未动。

#### 验证（第二批）
- `python tools/check_pack.py _rims_repo` → OK（1438 函数 / 1938 引用 / 1006 JSON 行）。
- 实机两次 reload 都报 `Failed to load function pubb:game/check`（13:47 在 `rims_void_y`，14:09 在 `rims_py`）：**根因不是 objective 创建顺序**，而是那条 `execute store result score @s <objective> …` 多写了一个 `rims_game` 参数（正确的是 `store result score @s rims_py run data get entity @s Pos[1] 100`）。已去掉多余参数并保留复用 `rims_py`（flow 后段马上覆盖，尸体箱不受影响）；等下一次 reload 验证。

### 2026-12-18 · 通用开场计划管理器（`rims:plan`）

> 回归清单新增 P1–P12。

#### 为什么

四个玩法的开场各写一套：互斥 12 条重复守卫、四套「等建图 + 倒计时 + 入场」。这次把开场收成一个计划管理器：一次只跑一份计划，阶段固定为「受理 → 备场 → 倒计时 → 入场」。

#### 新增 `rims:plan`

- `load`（计分板 + 钩子表）/ `open`（唯一入口，读 `req_*`）/ `taken`（互斥一张表）/ `tick` 及阶段函数（`tick_prepare`、`begin_countdown`、`tick_countdown`、`tick_hold`、`force_enter`、`enter`、`cancel`、`free`、`release`、`ready`）/ `status`。
- 钩子只回答「这一段做什么」：`admit` / `build` / `countdown_start` / `countdown_tick` / `hold` / `enter` / `abort`，由 `rims:plan/_hook` → `_call`（`$function $(f)`）分派；钩子必须是普通函数。
- 备场门禁：玩法在场地真正可用处调 `rims:plan/ready`；`parallel=1` 边建边倒数，`parallel=0` 建好再倒数；`req_hold_max` 控制强推，建图失败置 `plan_hold_stop` 后永不强推。

#### 四个玩法接入

- **PUBB**：`pubb:start`（大厅）与 `pubb:game/run`（直开）都只写 `req_*` 调 `rims:plan/open`；旧 `game/lobby_tick`、`game/lobby_launch` 删除；`mapgen/done` 改为调 `ready`；`flow` 的开场保险要求 `plan_phase=0`，不再抢跑；大厅 20 秒强推 / 建图失败不强推的语义保持不变。
- **战桥**：`start` → 计划；`start_impl` 变成受理钩子（守卫交给 `taken`）；`start_build` 建完调 `ready`；`countdown_tick` 读 `plan_timer` 只做显示，没有计划时保留自走兼容。
- **色盲派对**：同上；`gen_done` / `start_build` 调 `ready`；入场钩子 `colorparty:plan/enter` 显式 `execute in colorparty:arena` —— `round/first` 里的 `tp` 用当前执行维度坐标，在主世界直接调会把人 tp 到主世界。
- **天弃之子**：`lobby` / `start` → 计划；报名大厅与立即发车分成 `admit_lobby` / `admit_start`；`lobby/tick` 改读 `plan_timer`；`lobby/finish` 变成入场钩子；`arena/done` 调 `ready`；`game/tick` 不再自己跑报名时钟。

#### 其它

- `rims:load` 增加 `rims:plan/load`；`rims:tick` 在各玩法 tick 之后跑 `rims:plan/tick`。
- 四个 `stop` 入口统一调 `rims:plan/release`；`pubb:game/force_start` 先释放槽位。
- 新增 `probe:plan`；`probe:all` / `probe:help` 接入；`probe:anomaly` 增加「计划与玩法脱节 / 备场超 2 分钟 / 等场地超 60 秒」；四个 `status` 末尾都带计划面板。
- 新增 `tools/check_pack.py`：函数引用（含 `schedule clear`）、宏规则、tellraw/title/bossbar JSON、钩子表完整性一次查完（本轮结果 `OK`）。
- 独立审查落到代码里的修正：备场 2 分钟兜底自动取消；`enter` / `tick_countdown` 在「钩子反悔」后不再把计划复活或把结果覆盖成「已入场」；钩子缺键默认走 `nop`；`/reload` 清零 `plan_game/mode/…`；拒绝文案去掉 `<玩法>` 占位符；SWON 无人报名只播一次；派对「3」补回 bold；`probe:anomaly` 增加「备场 90 秒」与「建图失败停等」两项。
- 文档：新增 [开场计划管理器](开场计划管理器.md)；更新名称空间结构 / 游戏流程与状态机 / README / 回归清单。

#### 音乐播放（`rims:music`）

- 新增 `rims:music`：`load` / `play`（宏）/ `stop` / `lobby` / `pubg_start` / `pubg_shrink` / `pubg_final` / `pubg_deathmatch` / `swon_start` / `swon_transition` / `bridge_start` / `status`。
- 曲目全部来自资源包 `rims_basic_resource` 已注册的 `extrarims:music.aiobahn_81_*` 事件（velvet / grim / mad / last wake、welcome shot、vice、reckoning、omen、black mass）。
- 触发：大厅等待（PUBB / SWON 报名）随机四选一；PUBB 游戏开始 / 缩圈开始 / 最终阶段 / Deathmatch；SWON 游戏开始 / 转场；战桥游戏开始。随机二选一在 `pubg_shrink` 与 `pubg_final`。
- 停止：每首新曲先 `stop` 全量；入场、计划取消 / 释放、三玩法结束与中止都会停；`stopsound` 按 id 精确停，不动原版音乐。
- 接线：`rims:load` 调 `rims:music/load`；`rims:plan/{enter,cancel,release}` 停乐；`probe:music` 接入探针索引。
- 文档：[音乐播放](音乐播放.md)。

#### 天弃之子：入场状态对齐 PUBB

- `game/start` 补齐 PUBB 同款开局复位：清背包 / 装备 / 副手 / 末影箱 / 鞘翅、清场地掉落物、撤销旧物品 advancement；`keep_inventory true` 开局、`finish` 关掉；`immediate_respawn` 在 `swon:load` 统一打开。
- `player/return_player` 回城时除生命上限 20 外，再复位饥饿 20 / 饱和 20 / 疲劳 0、着火、氧气、摔落距离。
- 饥饿/饱和改为 20/20，并补 `foodTickTimer=0` 与 `saturation` 效果兜底（直接写 foodLevel 在 26.3 可能被饥饿同步盖掉）。
- 直开（`swon:start`）与手动 `/execute in swon:arena` 进场没有大厅清包，现在由 `game/start` 统一兜底。

#### 天弃之子：灭绝与换心链接

- **灭绝**：物品 id 从 `equipment.mainhand.id` / `equipment.offhand.id` 改为 `SelectedItem.id` / `Inventory[{Slot:-106b}].id`（26.3 玩家 NBT 里验证过的路径；旧路径读不到 id 时会直接 return，表现为「用了东西但什么都没发生」）。
- 新增 `item_used_on_block` advancement + `swon:disaster/item_used_on_block`，覆盖方块放置、桶、骨粉、打火石这类原先未覆盖的「对块使用」。
- 修「还没用完就灭绝」：`using_item` 不再立刻 clear，只记录物品并起 60t 延迟计时；食物/药水由 `consume_item` 完成时提前清并取消计时，弓/弩/投掷物等由 `extinction/tick` 的延迟兜底。`swon_ext_use` 只在 0 时起步，避免用弓时每 tick 重置计时。
- **换心链接**：`game/start` 在给参赛者重置状态后补一次 `trace:flush`，保证第一击的 `trace_hp` 快照存在（否则 `#link_amount` 为负被钳成 0，第一击不复制）；快照法仍算不出时用本 tick 的 `trace_pend` 兜底。

#### 天弃之子：高水位场地清理

- 洪水/岩浆能涨到 y=215 以上；`arena/clear` 的一根 16×16×255 柱子原本是一条 65,280 格的 fill，改为拆成 4 段（65–128 / 129–192 / 193–256 / 257–319，每段 16,384 格），避免单条过大时被 `max_block_modifications` 截断导致「清不掉高处的岩浆」。
- `swon:arena/build` 增加对局中守卫：`#state=1..4` 时拒绝手动重建并提示先 `swon:stop`（否则灾害边涨边清，永远清不干净）。

#### 天弃之子：场地还原与入场状态

- **场地还原**：`game/finish` 现在先把所有人送出 `swon:arena`（含观众），再 `schedule swon:arena/build 1t` 立即重建场地，把洪水 / 熔岩 / 裂谷 / 地震痕迹和木桶清干净；`game/start` 先把 `#map_dirty` 置 1，中途崩溃也能在下一局触发重建。
- 报名大厅的建图改为「脏 / 未就绪 / 版本不符才重建」，直接复用 finish 的重建结果，不再让玩家多等一次 20 秒。
- **入场状态**：`game/start` 在登记参赛后补一次 `gamemode survival`，修掉 `enter_one` 落脚判定失败时玩家以冒险模式参赛、不能挖不能打的问题。
- 建图失败不再把缺模块的图当就绪图：`arena/step` 只有 25 格全部成功才回填/完成，否则走 `arena/fail` 播报并保持未就绪。

#### 天弃之子：洪水节奏与凋零

- 洪水上升由每 2 / 1 / 0.5 秒一格改为 **每 10 / 7 / 5 秒一格**（I / II / III，200 / 140 / 100 tick），简报与实现状态同步。
- 修「有凋零图标但掉不了血」：原写法每秒给 `wither 1`（1 秒），而凋零的伤害判定是「剩余时长 % 40 == 0」，1 秒永远跨不过 40t，效果到期就被刷新。改为每 2 秒给 `wither 3`（3 秒），剩余时长会经过 40t，正常每 2 秒掉 1 点。

#### PUBB 缩圈音乐

- cue 3 从「只在第一次缩圈（shrink0）」改为「每个缩圈开始都放」：`shrink0`/`shrink1`/`shrink2`/`shrink3` 各自触发一次，`vice` / `reckoning` 随机。
- 每段缩圈跑完（`zone/phase0` 里 `phase0_time` 归零）调用 `rims:music/stop`，缩圈曲只覆盖本次缩圈；最后一次缩圈（39→7）属于最终阶段，仍由 cue 4 接手。

#### 天弃之子转场音乐

- SWON cue 3 由固定 `reckoning` 改为 `omen` / `vice` 每次随机一首。
- 转场音乐限制在转场时间内：`swon:phase/active_start`（灾害阶段开始）与 `swon:final/wait_start`（最后一次转场结束）调用 `rims:music/stop`，不再让转场曲延续到灾害时段。

#### 维度生物群系

- 四个场地维度（`pubb:arena` / `bridge:arena` / `colorparty:arena` / `swon:arena`）的 flat 生成器 `settings.biome` 全部改为 `minecraft:meadow`（草甸）：原地形层不动，只统一群系（水色 / 环境音 / 生物生成 / 天气表现）。dimension 注册表在进存档时读取，需退出重进（或重启服务器）才生效；已生成区块保留旧群系，需要 `/fillbiome` 或重新生成。

#### 未验证

- 未在游戏内实跑（本机没有起服务端）：静态检查通过，实际入场、倒计时手感与强推时序仍需按回归清单 P1–P12 验。
- 音乐未实机试听：9 个事件 id 与 ogg 文件已逐条核对（`sounds.json` 里 `volume` 均为 0.25），实际音量、切歌时机与「阶段结束即停」的手感需按回归清单 M1–M6 听一遍。
- 换维度清音：入场 cue（PUBB/SWON/战桥）改为写 `pending.id` + `schedule 4t` 后播；PUBB 的 cue 2 从 `zone/start/begin` 挪到 `drop/launch`（地面撒点模式留在 begin），避免起跳换维度时把刚播的 welcome shot 清掉。
- 声道来回：首版 `music` 完全没声（本机 `options.txt` 的 `soundCategory_music` 是 0.0）；临时改过 `ui`，按需求最终回到 `music`（`playsound ... music` / `stopsound @a music <id>`），使用前需把游戏「音乐」音量调高。文档里记了 `ui` / `master` 两个备用声道。

## 0.9.0 — 2026-12-18 · 天弃之子（swon）上架 + 全局修复

> 版本串已同步：`pack.mcmeta`、`rims:load` 聊天栏、`pubb:help`、`trace:probe` 均为 `0.9.0`。本轮内容：

### 天弃之子：完整一局

- **40 个灾害**（12 主刑 / 20 附加刑 / 8 条款）接入统一 start/tick/end；每个灾害带聊天简报、中英标题，主刑红 / 附加刑金 / 条款黄。
- **流程**：报名大厅（PUBB 同款等待区：tp -361 92 -307、清背包与药水、切冒险）→ 跳伞入场 → 10 秒转场 / 60 秒灾害时段 → 3 分钟终局等待 → DEATHMATCH（60 秒收 3×3 + 终局空投）。
- **场地图**：复用 PUBB 的 48×48 模块铺 5×5（0..239，中心 120），每局发车前重建；地面物资固定 20 个木桶。
- **UI**：bossbar（阶段 / 剩余 / 存活）、侧栏（生效中的灾害）、聊天预告与简报、分类配色的大标题。
- **结算**：冠军 / 平局 / 单人挑战结束 + 生存时间；回城清空全部局内标签、药水与分数。
- **开局状态复位**：发车与死灵契约返场时按 PUBB 同款重置——**基础生命上限 50**、生命回满、吸收清零、饥饿 20 / 饱和 5 / 疲劳 0、着火与氧气、XP 归零、摔落距离清零、药水清空、重力与跳跃力度回默认（`swon:player/reset_state`）；回城时生命上限还原 20。

### 全局修复

- **伤害追溯**：钩子不再跨玩法继承；开赛清非参赛者残留编号；归因窗口只认场上活人；环境死亡的展示残值（附魔「锋利 V」）清零；PUBB 环境/自杀面板拆分。
- **mapgen**：新增全局 `mg_dy` 与模块 `dy`；mangrove 两块按同一水准线统一 `y=79`。

### 迭代过程记录（2026-12-17 ~ 12-18）

### 2026-12-18 · 竞技规则、建图与灾害实装修复

- **竞技模式**：第 1 阶段必抽主刑；主刑持续 `cfg_x` 个阶段，到期后才抽下一条，正常主刑不重叠。每阶段在附加刑与条款中严格二选一，两者仅持续当前阶段；迭代额外主刑随迭代结束。
- **开场与大厅**：全员落地后进入 10 秒预备；报名 BossBar 改为单一刷新源并隐藏 PUBB 残留条。倒计时到 0 后不再减成 -1，地图完成后能正常自动发车。
- **场地图**：25 列模块放置后新增地下回填，65–91 为深板岩、92–96 为石头、97–100 为泥土；`map_ready` 延后到回填完成，避免空心地下和提前发车。
- **物资**：保持每局 20 个木桶，权重修正为 10:5:2；木桶改挂 PUBB 的 poor / medium / rich 完整根战利品表，不再只装填单个子池。
- **主刑**：熔岩三级统一 2 秒上升，并区分空气/非空气转换；陨石雨与人造物狂欢节间隔翻倍为 2 / 1 / 0.5 秒；冰雹改为落地引爆；死星直接清除顶层方块，避免 `destroy` 产生海量物品；飓风按等级半径/速度吸入对象并独立计时 7 秒。
- **周期伤害**：干旱、幽闭/社交恐惧、吊桥效应、无光地、黑暗恐惧、多动症、脆骨症统一为每 3 / 2 / 1 秒造成 1 点伤害。瘟疫不再每 tick 重置剧毒伤害周期。
- **条款**：生命之水改为直接短效再生 + 1/2/3 tick 计时清除；灭绝补充消耗完成触发链和物品 ID 暂存。方块放置与瞬发右键物品仍未完整覆盖。
- **验证**：相关函数引用、数值周期、JSON/宏规则及源码/live 哈希已做静态核验；实际回血、开箱、爆炸落点与组合灾害仍需按回归清单实机确认。

---

### 2026-12-18 · 天弃之子：入场改为跳伞 + 大厅等待流程

- **入场改为跳伞**：发车后每人随机落点、从该列地面 +40 格缓降（slow_falling 40 秒），落地不摔伤；不再投放额外物资箱（`game/skydive*`）。
- **大厅等待（PUBB 同款）**：`join` 直接把报名者送到等待区 -361 92 -307；`lobby` 开局把报名者拉回等待区、清背包与药水、切冒险（`lobby/gather`、`lobby/clear_one`）。
- **基础物资固定 20 个**木桶（无发光），由 `arena/done` 每局重建后撒一次。

---

### 2026-12-17 · 伤害追溯串台（天弃之子 + 战桥）

`trace:data cfg` 是全服共享的一份配置，`trace:cfg` 只在 `/reload` 时清钩子；玩法开局只改 `cfg.cause`、不清 `hook_*` 就会继承上一个玩法的钩子。


- **天弃之子（钩子继承）**：`swon:trace_adapt/load` 只改 `cfg.cause`，没清 `cfg.hook_kill/hook_float/hook_weapon`。PUBB 开过一局后，swon 的淘汰公示实际跑的是 `pubb:trace_adapt/kill`（读 `alive rims_game`，所以出现「剩余 0 人」），飘字也指向 PUBB 的 text_display。现在开赛时三个钩子全部 remove。
- **残留编号**：只给参赛者发 `trace_id`，没清非参赛者身上上一局的编号；一旦撞号，命中提示与记账会跑到观众头上。现在开赛 `scoreboard players reset @a[tag=!swon_alive] trace_id`。
- **归因窗口**：`swon_hit_recv` 原来对所有挨打的人生效（含旁观者），攻击侧 `sort=nearest` 可能挑中在别处挨了环境伤的观众。现在窗口与受害者选择器都加 `tag=swon_alive`。

---

### 2026-12-17 · 天弃之子：Deathmatch 接入 + 场地中心微调

- **中心 119 → 119.5**：地图是 5×5 个 48 格模块 = 0..239（240 格），中心应在 119.5。之前边界 239 居中 119 会盖成 -0.5..238.5，最外一列被切掉半格。现在边界、落点、复活点、飓风风眼、临时石台、探针全部改用 119.5；边界 239 居中 119.5 正好是 0..239。
- **洪水 / 熔岩铺满 0..239**：原来四个象限停在 238，最后一列永远不淹。
- **Deathmatch 接入**：`final/start` 起 60 秒收圈 + 终局空投（`final/{threat_start,threat_tick,drop,schedule_drop}`，TNT/凋灵头/龙息/伤害药水，间隔 8s→1s），`final/tick` 计时并在到点后 `final/zone_lock` 锁定 3×3；清场时 `schedule clear` 两条投放链并 `kill @e[tag=swon_final]`。

---

### 2026-12-17 · 天弃之子界面改版

- **预告改聊天框**：`[预告] 洪水（Flood）· 等级 II`，不再占用 title。
- **生效改大号 title/subtitle**：主刑红色、附加刑金色、条款黄色；多条按 40 tick 依次弹（`ui/title_pump` 队列），不再互相抢时间。
- **去掉底部 actionbar**（`ui/actionbar*` 已删）。
- **侧栏改为「正在生效的灾害」列表**：条目名=中文灾名、分数=等级，空列表显示「无灾害」；阶段/剩余/存活改由进度条标题承载。
- 相关：`ui/{setup,tick,update,cleanup,title_*}`,`disaster/phase/forecast*`, `disaster/activate/current`。

---

### 2026-12-17 · 天弃之子：界面 / 阶段兜底 / 生存模式

**症状**：进得去、打得起来，但没有 HUD、看不到灾害与阶段，进去还是冒险模式。

**原因**：

- `swon:disaster/phase/forecast_show` 用了 `title @a times 10 70 20` —— 26.3 不认 `times` 子命令，整条函数**加载失败**（23:15 / 23:16 两次 reload 报 `Can't parse function line 2`），预告一条都不弹。
- 灾害时段只靠 `#timer` 单向倒计：一旦被别的写法覆盖或没到 0，阶段就永远不结算（23:16 那局只激活了第一阶段的 3 个事件，之后 213 秒再没有新灾害）。
- `swon:join` 把玩家设成冒险模式，进场后没恢复生存，打不了人、挖不了方块（日志 23:18 玩家自己在 `/gamemode survival`）。
- 全包没有任何 bossbar / 侧栏 / actionbar，玩家看不到阶段、剩余时间、当前灾害。

**改法**：新增 `swon:ui/{setup,tick,update,actionbar,actionbar_show,cleanup}`（bossbar + 侧栏 + actionbar，写法对齐 bridge/colorparty）；`enter_one` 落地即切 `gamemode survival`；`forecast_show` 去掉 `times`；灾害播报改中文名+等级并在生效瞬间弹 title；`phase/active_tick` 增加 `#phase_tick` 兜底计时，`phase/end` 防重入，`phase/prepare` 抽空补一个主刑，`phase/start` 空计划给出提示；`probe:swon` 增加计划条数 / 活跃事件 / 阶段计时。

**验证**：审计 0 JSON 错误、0 缺失函数引用；title/tellraw JSON 42 条全部可解析。

---

### 2026-12-17 · 天弃之子场地图/预告/物资 + mangrovert 接缝校准

**mangrove 组高度重校**：先前按「地面众数」校准（lt 24 / rt 28）得到 `mangrovert` 降 4 到 70，实测整体比其它组矮 8～9 格。两块是**同一水准线截取**的（两半水面都在结构内 y=27），因此必须共用同一个 `y`：标准水面 106 → `y = 79`，即 `mangrovelt` / `mangrovert` 同为 79（陆地 107 / 水面 106），接缝与水面都齐平。`swon:arena/build` 的地图版本随之升到 3，`swon:start` 会自动重建。

**天弃之子**：

- 场地图改为复用 PUBB 的 48×48 岛屿模块：`swon:arena/build` 用 `pubb:mapgen/modules` 的同一批模板与 y 校准随机铺 5×5 = 25 格，覆盖 x/z 0..239；清场按 16×16 区块柱分 225 段，地基从 65 填 deepslate、顶部 4 层换泥土。每局报名时重建，建完释放 forceload。
- 灾害预告改用 `title` / `subtitle`：标题是中文灾名，副标题是英文名 + 等级（`Tier I/II/III`），多条按 30 tick 依次弹出。注册表补 `main_en / add_en / clause_en`。
- 物资：`arena/done` 在场地里随机撒 28 个木桶，用 `pubb:loot_table/{poor,medium,rich}`（10:5:2 权重）装填。
- 伤害追溯：`trace_id` 改单趟发号（原先每人拿到同一个编号，追溯对象全串）；淘汰归因改读 `swon_att`（`trace_att` 在 `trace:hit` 里读完即清）；原因文案按「灾名 等级 / 玩家 / 环境」三档。

**验证**：`pubb:mapgen/modules` 两块 y 分别为 74 / 70；swon 审计 0 JSON 错误、0 缺失函数引用；102 条 tellraw/title JSON 全部可解析。

---

### 2026-12-16 · 修：色盲派对重铺棋盘的间隙会让存活玩家掉下去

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

**验证**：780 个函数 id、165 张战利品表、77 个 advancement、31 个结构的引用闭合检查 0 悬空；全部 json 可解析。详见 [名称空间重构](archive/history/名称空间重构_2026-12-14.md)。

**破坏性**：`/function rims:game/run` 这类旧写法失效，入口换成 `pubb:`；对照表见 [名称空间结构](名称空间结构.md)。

---

### 2026-12-13 · 可投掷火焰弹威力 4 → 3，并核对「同款方向问题」

- `item/throwable_fire_charge/player/trigger/consumed`：`ExplosionPower` / `explosion_power` 由 **4 → 3**（原版火焰弹为 1）。
- 同款问题核对（对照上一轮 RPG 的那几个坑）：
  - **方向**：没有同样的错。它走公共工具 `rims:util/get_direction_vector`，两端都以**脚下**为基准（`@s.Pos` 与 `positioned ^ ^ ^1` 的差），不依赖 1.62 视高，潜行/爬行/缩放都不影响；
  - **`var` 计分板**：`get_direction_vector` 第一行就 `objectives add var`，新世界也不会算出零向量；
  - **残留标记**：`get_direction_vector/2` 用的是刚召唤的 `@s`（不是 `sort=nearest`），末尾 `kill @s`，不会被旧标记带偏；
  - **NBT 键名**：`fireball` = `LargeFireball`，26.3 仍然是 `ExplosionPower`（camelCase，反编译确认）；`Owner` 也仍是 `Projectile` 的存盘键（反编译确认），两个都写对了。
- 唯一与 RPG 不同的地方（不是错）：生成点用的是「脚下 + 视线前方 1 格」（共用 `shoot_in_direction` 的既有行为），比准星低约 1.62 格；
  低头对着脚边扔时 `^ ^ ^1` 可能落在实心方块里，会立刻引爆自伤。要改成「眼前出膛」，得把「算方向」和「定生成点」拆开（不能直接给调用加 `anchored eyes`，否则差值会多出 1.62，反而复现 RPG 的老 bug）。

---
### 2026-12-13 · 修：铁拳火箭筒初始方向（视高假设 + var 板）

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
### 2026-12-13 · 战桥删掉风弹；全程抗性 III → I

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
### 2026-12-13 · 战桥分队恢复「随机」

**问题**：上一轮把「随机 50/50 + balance」换成「补进人少的那队」时，遍历用的是 `@a` 的固定顺序，于是分队其实变成了确定的——两人开局永远「第一个进服的去红队」，看起来像随机坏了。

- `game/split`：第 2 遍不再直接 `as @a[...] run split_one`，改为先给没队标的人打 `br_need`，再交给 `game/split_pick`。
