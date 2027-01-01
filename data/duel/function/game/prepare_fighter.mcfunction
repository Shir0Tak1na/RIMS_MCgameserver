# 选手入场前状态准备：先记录入场前模式（天坑退场会把模式改回生存），再按正常规则退出天坑（若在局内），最后保存主世界回传坐标、清背包/状态、满血满饱食、接入 trace: 伤害统计
# 入场前的游戏模式在退出天坑之前记录，终局/释放时原样恢复。
scoreboard players set @s duel_gm 0
execute if entity @s[gamemode=creative] run scoreboard players set @s duel_gm 1
execute if entity @s[gamemode=adventure] run scoreboard players set @s duel_gm 2
execute if entity @s[gamemode=spectator] run scoreboard players set @s duel_gm 3
function rims:transfer/leave_pit
function duel:lobby/save_pos
scoreboard players operation @s duel_match = #match duel_tmp
clear @s
effect clear @s
gamemode survival @s
effect give @s minecraft:instant_health 1 10 true
effect give @s minecraft:saturation 1 10 true
scoreboard players set @s duel_heal 0
scoreboard players set @s duel_bolt 0
scoreboard players set @s duel_bolt_off 0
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
