# /reload 会重跑 pubb:load，把 PUBB 的播报/飘字钩子写回共享的 trace:data cfg；
# swon 对局中必须立刻夺回，否则淘汰播报、伤害飘字都会变成 PUBB 版本
execute if score #state swon_state matches 1..4 if data storage trace:data cfg.hook_kill run function swon:trace_adapt/load
execute if score #state swon_state matches 1..4 run function swon:player/death_tick
execute if score #state swon_state matches 1..4 run function swon:player/drought_tick
execute if score #state swon_state matches 1..4 run function swon:game/solo_tick
execute if score #state swon_state matches 1..4 run function swon:game/check_alive
# 持续事件在转场、灾害时段、终局等待及 deathmatch 都要逐 tick 运行。
execute if score #state swon_state matches 1..4 run function swon:disaster/tick
# 报名中（6）的倒计时 / 进度条由 rims:plan 逐 tick 调用 swon:lobby/tick，这里不再重复
# 生存时间每秒 +1（覆盖转场 / 灾害阶段 / 终局等待 / deathmatch）
scoreboard players add #life_clock swon_tmp 1
execute if score #life_clock swon_tmp matches 20.. run scoreboard players set #life_clock swon_tmp 0
execute if score #state swon_state matches 1..4 if score #life_clock swon_tmp matches 0 run function swon:player/life_tick
execute if score #state swon_state matches 1 run function swon:phase/transition_tick
execute if score #state swon_state matches 2 run function swon:phase/active_tick
execute if score #state swon_state matches 3 run function swon:final/wait_tick
execute if score #state swon_state matches 4 run function swon:final/tick
execute if score #state swon_state matches 1..4 run function swon:ui/tick
# 大厅倒计时期间顶部只显示统一条 rims:lobby（由 rims:plan 驱动）；进入对局（state 1..4）后由 ui/tick → ui/update 接管本玩法对局条 swon:phase
# 归因窗口：swon_hit 倒数到 0 就撤掉「刚挨打」标记与最近攻击者，
# 免得之后摔落 / 虚空 / 岩浆仍然记到上一个攻击者头上（与 PUBB killfeed/tick 同一套节奏）
execute as @a[scores={swon_hit=1..}] run scoreboard players remove @s swon_hit 1
execute as @a[scores={swon_hit=0}] run tag @s remove swon_hit_recv
execute as @a[scores={swon_hit=0}] run scoreboard players reset @s swon_att
# 灾害受击提示优先保留 3 秒，冷却结束后才恢复持续灾害轮播
execute as @a[scores={swon_ab_cd=1..}] run scoreboard players remove @s swon_ab_cd 1
