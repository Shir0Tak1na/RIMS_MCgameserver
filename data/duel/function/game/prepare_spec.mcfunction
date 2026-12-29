# 观战者入场准备（@s）：先记录入场前模式（天坑退场会把模式改回生存），再按正常规则退出天坑（若在局内），最后记录回传位置、切旁观并传送到 duel:arena 当前地图观战点。
# 入场前的游戏模式在退出天坑之前记录，退出观战时原样恢复。
scoreboard players set @s duel_gm 0
execute if entity @s[gamemode=creative] run scoreboard players set @s duel_gm 1
execute if entity @s[gamemode=adventure] run scoreboard players set @s duel_gm 2
execute if entity @s[gamemode=spectator] run scoreboard players set @s duel_gm 3
function rims:transfer/leave_pit
function duel:lobby/save_pos
scoreboard players operation @s duel_match = #match duel_tmp
tag @s add duel_spec
gamemode spectator @s
execute in duel:arena run function #duel:map/spectate
tellraw @s [{"text":"[Duel] ","color":"gold","bold":true},{"text":"已进入观战（旁观模式）。随时点击 ","color":"gray"},{"text":"[退出观战]","color":"red","bold":true,"click_event":{"action":"run_command","command":"/trigger duel_spec set 2"},"hover_event":{"action":"show_text","value":"返回主世界原位置"}}]
