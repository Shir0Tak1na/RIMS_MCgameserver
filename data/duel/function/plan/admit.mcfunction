# rims:plan admit 钩子（非宏）：确定本局 Kit、解析 Kit 元信息并进入 60 秒报名。
execute if score #req_kit duel_tmp matches 1.. run scoreboard players operation kit duel_cfg = #req_kit duel_tmp
scoreboard players set #req_kit duel_tmp -1
scoreboard players operation #kit duel_tmp = kit duel_cfg
scoreboard players set #kit_ok duel_tmp 0
scoreboard players set #map_pool duel_tmp 1
scoreboard players set #kit_fight_sec duel_tmp 0
scoreboard players set #kit_force_draw duel_tmp 0
data modify storage duel:data kit_name set value "Classic"
function #duel:kit/meta
execute unless score #kit_ok duel_tmp matches 1 run tellraw @a {"text":"[Duel] 未知的 Kit 编号，开局已取消。","color":"red"}
execute unless score #kit_ok duel_tmp matches 1 run scoreboard players set plan_reject rims_plan 1
execute unless score #kit_ok duel_tmp matches 1 run return 0
tag @a[tag=duel_pending] remove duel_pending
scoreboard players operation #signup duel_tmp = signup_sec duel_cfg
scoreboard players set #abort_silent duel_tmp 0
scoreboard players set #build_ok duel_tmp 0
scoreboard players set #state duel_state 1
