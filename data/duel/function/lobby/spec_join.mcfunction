# @s 非参赛玩家点击观战：记录主世界位置，切旁观并传送到当前地图观战点。
execute unless score #state duel_state matches 2..3 run return 0
execute if entity @s[tag=duel_fighter] run return 0
execute if entity @s[tag=duel_spec] run tellraw @s {"text":"[Duel] 你已经在观战中了。","color":"gray"}
execute if entity @s[tag=duel_spec] run return 0
execute unless dimension minecraft:overworld run tellraw @s {"text":"[Duel] 请在主世界点击观战。","color":"red"}
execute unless dimension minecraft:overworld run return 0
function duel:lobby/save_pos
tag @s add duel_spec
gamemode spectator @s
execute in duel:arena run function #duel:map/spectate
tellraw @s [{"text":"[Duel] ","color":"gold","bold":true},{"text":"已进入观战。随时点击 ","color":"gray"},{"text":"[退出观战]","color":"red","bold":true,"click_event":{"action":"run_command","command":"/trigger duel_spec set 2"},"hover_event":{"action":"show_text","value":"返回主世界原位置"}}]
