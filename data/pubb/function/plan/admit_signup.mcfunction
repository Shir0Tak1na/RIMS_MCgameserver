# 报名模式（mode 1）的受理：只清理旧局/准备地图，不提前拉人、清包或改模式
# 报名名单由 rims:signup 管理；入场时才转成 pubb_roster → alive
scoreboard players set #abort_silent rims_signup 1
function pubb:game/stop
scoreboard players set #abort_silent rims_signup 0
scoreboard players reset @a kf_attacker
tag @a remove kf_hurt
tag @a remove kf_recent_killer
scoreboard players reset @a kf_recent_k
function trace:reset
function pubb:trace_adapt/load
setworldspawn -361 92 -307
scoreboard players set state rims_game 1
function pubb:hud/acquire
scoreboard players set #map_ready rims_game 0
scoreboard players set #wait_extra rims_game 0
scoreboard players set lobby_time rims_game 0
# 倒计时长度取 cfg_lobby（秒 → tick），与旧大厅规则保持一致
execute unless score #20 rims_cfg matches 20.. run scoreboard players set #20 rims_cfg 20
execute if score cfg_lobby rims_cfg matches 1.. run scoreboard players operation plan_ticks rims_plan = cfg_lobby rims_cfg
execute unless score cfg_lobby rims_cfg matches 1.. run scoreboard players set plan_ticks rims_plan 60
scoreboard players operation plan_ticks rims_plan *= #20 rims_cfg
scoreboard players operation lobby_time rims_game = plan_ticks rims_plan
