# 受理钩子（PUBB）：mode 1 报名模式只清理旧局和准备后台建图；
# mode 2 直开（/game/run）保留旧的清场、等待区与清包行为。
execute if score plan_mode rims_plan matches 1 run function pubb:plan/admit_signup
execute if score plan_mode rims_plan matches 1 run return 0
# 以下仅 mode 2 直开可达；报名模式已在上方分流
function pubb:game/stop
# 击杀信息 / 伤害追溯的累计不能带着上一局的数进新局
scoreboard players reset @a kf_attacker
tag @a remove kf_hurt
tag @a remove kf_recent_killer
scoreboard players reset @a kf_recent_k
function trace:reset
# 伤害追溯的文案来源重指回 PUBB（战桥开局会把它指到 bridge:trace）
function pubb:trace_adapt/load
# 建图期间把人放到准备区，避免被清空 / 填充波及
function pubb:lobby/tp
setworldspawn -361 92 -307
scoreboard players set state rims_game 1
function pubb:hud/acquire
scoreboard players set #map_ready rims_game 0
scoreboard players set #wait_extra rims_game 0
scoreboard players set lobby_time rims_game 0
