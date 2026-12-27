# rims:plan enter 钩子（非宏）：满 2 人开房间开打；不足 2 人自动取消。
execute unless score #build_ok duel_tmp matches 1 run scoreboard players set plan_reject rims_plan 1
execute unless score #build_ok duel_tmp matches 1 run return 0
scoreboard players set #signup duel_tmp 0
execute store result score #pending duel_tmp run execute if entity @a[tag=duel_pending]
execute unless score #pending duel_tmp matches 2 run tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"text":"报名结束，人数不足 2 人（当前 ","color":"red"},{"score":{"name":"#pending","objective":"duel_tmp"},"color":"yellow"},{"text":"/2），已自动取消。","color":"red"}]
execute unless score #pending duel_tmp matches 2 run scoreboard players set #abort_silent duel_tmp 1
execute unless score #pending duel_tmp matches 2 run scoreboard players set plan_reject rims_plan 1
execute unless score #pending duel_tmp matches 2 run return 0
function duel:game/start
