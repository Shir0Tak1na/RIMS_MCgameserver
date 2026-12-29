# 选手入场前状态准备：若仍在天坑对局中先退出天坑回主世界，再保存回传坐标、清背包/状态、满血满饱食、接入 trace: 伤害统计
execute if entity @s[tag=pit_player] run function rims:transfer/leave_pit
function duel:lobby/save_pos
clear @s
effect clear @s
gamemode survival @s
effect give @s minecraft:instant_health 1 10 true
effect give @s minecraft:saturation 1 10 true
scoreboard players set @s duel_heal 0
scoreboard players set @s duel_hp_last 200
scoreboard players set @s duel_death 0
scoreboard players add @s duel_wins 0
# 接入 RIMS 通用伤害追溯层 trace:
tag @s add trace_on
scoreboard players add #pid rims_kf 1
scoreboard players operation @s trace_id = #pid rims_kf
function trace:reset_one
scoreboard players set @s trace_out 0
scoreboard players set @s trace_in 0
advancement revoke @s only duel:trace/attack
advancement revoke @s only duel:trace/hurt
