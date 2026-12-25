# 内部辅助：统一通过 rims:plan/open 开启 60 秒 1v1 报名。
scoreboard players set #20 duel_tmp 20
scoreboard players operation req_ticks rims_plan = signup_sec duel_cfg
scoreboard players operation req_ticks rims_plan *= #20 duel_tmp
scoreboard players set req_game rims_plan 6
scoreboard players set req_mode rims_plan 1
scoreboard players set req_parallel rims_plan 1
scoreboard players set req_hold_max rims_plan 0
scoreboard players set req_force rims_plan 0
function rims:plan/open
scoreboard players set #req_kit duel_tmp -1
