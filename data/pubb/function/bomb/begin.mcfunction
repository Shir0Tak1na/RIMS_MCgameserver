# 预告结束：开始轰炸
scoreboard players set #bomb_state safe_zone 3
scoreboard players set #bomb_cd safe_zone 300
scoreboard players set #bomb_dcd safe_zone 0
scoreboard players set #bomb_alt safe_zone 0
title @a actionbar {"text":"[轰炸区] 空袭开始！","color":"red","bold":true}
execute as @a at @s run playsound minecraft:entity.ghast.shoot master @s ~ ~ ~ 1 0.8
