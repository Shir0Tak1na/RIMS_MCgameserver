# 内部辅助：统一通过 rims:plan/open 开启 60 秒 1v1 报名。
# 先记录本次 open 前是否已有活跃计划：只有真正成功开启新的 Duel 计划（排队被拒/失败都不算），才让选择 Kit 模式的人自动报名正常单挑位。
scoreboard players set #open_was_active duel_tmp 0
execute if score plan_phase rims_plan matches 1..5 run scoreboard players set #open_was_active duel_tmp 1
scoreboard players set #20 duel_tmp 20
scoreboard players operation req_ticks rims_plan = signup_sec duel_cfg
scoreboard players operation req_ticks rims_plan *= #20 duel_tmp
scoreboard players set req_game rims_plan 7
scoreboard players set req_mode rims_plan 1
scoreboard players set req_parallel rims_plan 1
scoreboard players set req_hold_max rims_plan 0
scoreboard players set req_force rims_plan 0
function rims:plan/open
scoreboard players set #req_kit duel_tmp -1
execute if score #open_was_active duel_tmp matches 0 if score plan_game rims_plan matches 7 if score plan_phase rims_plan matches 1..5 run function duel:join/duel
