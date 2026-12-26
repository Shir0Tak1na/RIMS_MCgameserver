# 异常探针：只报不符合预期的情况
scoreboard objectives add probe dummy
scoreboard players set #an probe 0
tellraw @s [{"text":"── 异常自检 ──","color":"dark_red"}]
# 1 PUBB 对局中但圈心缺失
execute if score state rims_game matches 4..7 in pubb:arena unless entity @e[type=armor_stand,tag=zonez_centre,limit=1,distance=0..] run tellraw @s [{"text":"[PUBB] 对局进行中却没有圈心标记：进度条不走、缩圈中心不对","color":"red"}]
execute if score state rims_game matches 4..7 in pubb:arena unless entity @e[type=armor_stand,tag=zonez_centre,limit=1,distance=0..] run scoreboard players add #an probe 1
# 2 PUBB 对局中但物资点数为 0
execute if score state rims_game matches 4..7 if score #loot_pts rims_game matches 0 run tellraw @s [{"text":"[PUBB] 对局进行中但地面物资点为 0：撒点链路可能断了","color":"red"}]
execute if score state rims_game matches 4..7 if score #loot_pts rims_game matches 0 run scoreboard players add #an probe 1
# 3 战桥运行中但就绪标记为 0
execute if score state br_state matches 1..5 unless score #ready br_tmp matches 1 run tellraw @s [{"text":"[战桥] 运行中但 #ready 不是 1：场地可能没建，restore 会被跳过","color":"red"}]
execute if score state br_state matches 1..5 unless score #ready br_tmp matches 1 run scoreboard players add #an probe 1
# 4 派对运行中但棋盘不在
execute in colorparty:arena if score state cp_state matches 1..5 if block 0 200 0 minecraft:air run tellraw @s [{"text":"[派对] 运行中但棋盘缺失（y200 中心是空气）","color":"red"}]
execute in colorparty:arena if score state cp_state matches 1..5 if block 0 200 0 minecraft:air run scoreboard players add #an probe 1
# 5 多个玩法同时运行（互斥被破坏）
execute if score state rims_game matches 1..7 if score state br_state matches 1..5 run tellraw @s [{"text":"[互斥] PUBB 与战桥同时在运行","color":"red"}]
execute if score state rims_game matches 1..7 if score state br_state matches 1..5 run scoreboard players add #an probe 1
execute if score state rims_game matches 1..7 if score state cp_state matches 1..5 run tellraw @s [{"text":"[互斥] PUBB 与色盲派对同时在运行","color":"red"}]
execute if score state rims_game matches 1..7 if score state cp_state matches 1..5 run scoreboard players add #an probe 1
execute if score state br_state matches 1..5 if score state cp_state matches 1..5 run tellraw @s [{"text":"[互斥] 战桥与色盲派对同时在运行","color":"red"}]
execute if score state br_state matches 1..5 if score state cp_state matches 1..5 run scoreboard players add #an probe 1
execute if score #state swon_state matches 1..6 if score state rims_game matches 1..7 run tellraw @s [{"text":"[互斥] 天弃之子与 PUBB 同时在运行","color":"red"}]
execute if score #state swon_state matches 1..6 if score state rims_game matches 1..7 run scoreboard players add #an probe 1
execute if score #state swon_state matches 1..6 if score state br_state matches 1..5 run tellraw @s [{"text":"[互斥] 天弃之子与战桥同时在运行","color":"red"}]
execute if score #state swon_state matches 1..6 if score state br_state matches 1..5 run scoreboard players add #an probe 1
execute if score #state swon_state matches 1..6 if score state cp_state matches 1..6 run tellraw @s [{"text":"[互斥] 天弃之子与色盲派对同时在运行","color":"red"}]
execute if score #state swon_state matches 1..6 if score state cp_state matches 1..6 run scoreboard players add #an probe 1
execute if score #state fbo_state matches 1..3 if score state rims_game matches 1..7 run tellraw @s [{"text":"[互斥] FBO 与 PUBB 同时在运行","color":"red"}]
execute if score #state fbo_state matches 1..3 if score state rims_game matches 1..7 run scoreboard players add #an probe 1
execute if score #state fbo_state matches 1..3 if score state br_state matches 1..5 run tellraw @s [{"text":"[互斥] FBO 与战桥同时在运行","color":"red"}]
execute if score #state fbo_state matches 1..3 if score state br_state matches 1..5 run scoreboard players add #an probe 1
execute if score #state fbo_state matches 1..3 if score state cp_state matches 1..6 run tellraw @s [{"text":"[互斥] FBO 与色盲派对同时在运行","color":"red"}]
execute if score #state fbo_state matches 1..3 if score state cp_state matches 1..6 run scoreboard players add #an probe 1
execute if score #state fbo_state matches 1..3 if score #state swon_state matches 1..6 run tellraw @s [{"text":"[互斥] FBO 与天弃之子同时在运行","color":"red"}]
execute if score #state fbo_state matches 1..3 if score #state swon_state matches 1..6 run scoreboard players add #an probe 1
execute if score #state pit_state matches 1 if score state rims_game matches 1..7 run tellraw @s [{"text":"[互斥] 天坑与 PUBB 同时在运行","color":"red"}]
execute if score #state pit_state matches 1 if score state rims_game matches 1..7 run scoreboard players add #an probe 1
execute if score #state pit_state matches 1 if score state br_state matches 1..5 run tellraw @s [{"text":"[互斥] 天坑与战桥同时在运行","color":"red"}]
execute if score #state pit_state matches 1 if score state br_state matches 1..5 run scoreboard players add #an probe 1
execute if score #state pit_state matches 1 if score state cp_state matches 1..6 run tellraw @s [{"text":"[互斥] 天坑与色盲派对同时在运行","color":"red"}]
execute if score #state pit_state matches 1 if score state cp_state matches 1..6 run scoreboard players add #an probe 1
execute if score #state pit_state matches 1 if score #state swon_state matches 1..6 run tellraw @s [{"text":"[互斥] 天坑与天弃之子同时在运行","color":"red"}]
execute if score #state pit_state matches 1 if score #state swon_state matches 1..6 run scoreboard players add #an probe 1
execute if score #state pit_state matches 1 if score #state fbo_state matches 1..3 run tellraw @s [{"text":"[互斥] 天坑与 FBO 同时在运行","color":"red"}]
execute if score #state pit_state matches 1 if score #state fbo_state matches 1..3 run scoreboard players add #an probe 1
execute if score #state duel_state matches 1..4 if score state rims_game matches 1..7 run tellraw @s [{"text":"[互斥] 单挑与 PUBB 同时在运行","color":"red"}]
execute if score #state duel_state matches 1..4 if score state rims_game matches 1..7 run scoreboard players add #an probe 1
execute if score #state duel_state matches 1..4 if score state br_state matches 1..5 run tellraw @s [{"text":"[互斥] 单挑与战桥同时在运行","color":"red"}]
execute if score #state duel_state matches 1..4 if score state br_state matches 1..5 run scoreboard players add #an probe 1
execute if score #state duel_state matches 1..4 if score state cp_state matches 1..6 run tellraw @s [{"text":"[互斥] 单挑与色盲派对同时在运行","color":"red"}]
execute if score #state duel_state matches 1..4 if score state cp_state matches 1..6 run scoreboard players add #an probe 1
execute if score #state duel_state matches 1..4 if score #state swon_state matches 1..6 run tellraw @s [{"text":"[互斥] 单挑与天弃之子同时在运行","color":"red"}]
execute if score #state duel_state matches 1..4 if score #state swon_state matches 1..6 run scoreboard players add #an probe 1
execute if score #state duel_state matches 1..4 if score #state fbo_state matches 1..3 run tellraw @s [{"text":"[互斥] 单挑与 FBO 同时在运行","color":"red"}]
execute if score #state duel_state matches 1..4 if score #state fbo_state matches 1..3 run scoreboard players add #an probe 1
execute if score #state duel_state matches 1..4 if score #state pit_state matches 1 run tellraw @s [{"text":"[互斥] 单挑与天坑同时在运行","color":"red"}]
execute if score #state duel_state matches 1..4 if score #state pit_state matches 1 run scoreboard players add #an probe 1
# 6 开场计划与玩法状态脱节：计划在跑，对应玩法却回到 0（回调丢了 / 被外部归零）
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan matches 1 if score state rims_game matches 0 run tellraw @s [{"text":"[计划] PUBB 的开场计划在跑，但 state rims_game 已经是 0","color":"red"}]
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan matches 1 if score state rims_game matches 0 run scoreboard players add #an probe 1
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan matches 2 if score state br_state matches 0 run tellraw @s [{"text":"[计划] 战桥的开场计划在跑，但 state br_state 已经是 0","color":"red"}]
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan matches 2 if score state br_state matches 0 run scoreboard players add #an probe 1
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan matches 3 if score state cp_state matches 0 run tellraw @s [{"text":"[计划] 色盲派对的开场计划在跑，但 state cp_state 已经是 0","color":"red"}]
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan matches 3 if score state cp_state matches 0 run scoreboard players add #an probe 1
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan matches 5 if score #state fbo_state matches 0 run tellraw @s [{"text":"[计划] FBO 的开场计划在跑，但 #state fbo_state 已经是 0","color":"red"}]
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan matches 5 if score #state fbo_state matches 0 run scoreboard players add #an probe 1
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan matches 6 if score plan_mode rims_plan matches 2 if score #state pit_state matches 0 run tellraw @s [{"text":"[计划] 天坑直开计划（mode 2）在跑，但 #state pit_state 已经是 0","color":"red"}]
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan matches 6 if score plan_mode rims_plan matches 2 if score #state pit_state matches 0 run scoreboard players add #an probe 1
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan matches 7 if score #state duel_state matches 0 run tellraw @s [{"text":"[计划] 单挑的开场计划在跑，但 #state duel_state 已经是 0","color":"red"}]
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan matches 7 if score #state duel_state matches 0 run scoreboard players add #an probe 1
# 7 备场偏慢：计划进了备场但 90 秒还没拿到场地就绪（120 秒会自动取消，先看 diag / 模板）
execute if score plan_phase rims_plan matches 2 if score plan_age rims_plan matches 1800.. run tellraw @s [{"text":"[计划] 备场超过 90 秒仍未就绪：看 /function probe:plan 与对应玩法的 diag（120 秒会自动取消）","color":"red"}]
execute if score plan_phase rims_plan matches 2 if score plan_age rims_plan matches 1800.. run scoreboard players add #an probe 1
# 7b 建图失败后停在大厅：这是刻意不强推，但槽位会一直被占，需要管理员处理
execute if score plan_phase rims_plan matches 5 if score plan_hold_stop rims_plan matches 1 run tellraw @s [{"text":"[计划] 建图失败，计划停在等待阶段（不会强推）；确认后用该玩法的 stop 归位","color":"red"}]
execute if score plan_phase rims_plan matches 5 if score plan_hold_stop rims_plan matches 1 run scoreboard players add #an probe 1
# 8 等场地过久：倒计时已归零 60 秒还没等到
execute if score plan_phase rims_plan matches 5 if score plan_hold rims_plan matches 1200.. run tellraw @s [{"text":"[计划] 倒计时归零后已等场地 60 秒，建图可能失败（PUBB 看 #map_failed）","color":"red"}]
execute if score plan_phase rims_plan matches 5 if score plan_hold rims_plan matches 1200.. run scoreboard players add #an probe 1
tellraw @s [{"text":"异常项合计 ","color":"gray"},{"score":{"name":"#an","objective":"probe"}}]
execute if score #an probe matches 0 run tellraw @s [{"text":"未发现已知异常。","color":"green"}]
