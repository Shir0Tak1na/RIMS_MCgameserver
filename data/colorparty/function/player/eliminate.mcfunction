execute if entity @s[tag=cp_eliminated] run return 0
tag @s remove cp_alive
tag @s add cp_eliminated
gamemode spectator @s
execute in colorparty:arena run tp @s 0.5 221 16.5 180 0
clear @s
title @s subtitle {"text":"站错颜色，掉落出局","color":"gray"}
title @s title {"text":"ELIMINATED","color":"red","bold":true}
execute in colorparty:arena run playsound minecraft:entity.player.hurt master @a ~ ~ ~ 1 1
