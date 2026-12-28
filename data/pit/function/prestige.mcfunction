# /function pit:prestige：满级后转生，等级回到 1、经验清零，金币与累计击杀保留。
function pit:load
execute unless entity @s[type=minecraft:player] run return 0
execute unless score #state pit_state matches 1 run tellraw @s {"text":"[天坑] 请先加入一场天坑对局。","color":"red"}
execute unless score #state pit_state matches 1 run return 0
execute unless entity @s[tag=pit_player] run tellraw @s {"text":"[天坑] 只有参战玩家可以转生。","color":"red"}
execute unless entity @s[tag=pit_player] run return 0
execute unless score @s pit_level >= max_level pit_cfg run tellraw @s {"text":"[天坑] 需要达到最高等级才能转生。","color":"red"}
execute unless score @s pit_level >= max_level pit_cfg run return 0
execute unless score @s pit_prestige < prestige_max pit_cfg run tellraw @s {"text":"[天坑] 已达到转生上限。","color":"gold"}
execute unless score @s pit_prestige < prestige_max pit_cfg run return 0
scoreboard players add @s pit_prestige 1
scoreboard players set @s pit_level 1
scoreboard players set @s pit_xp 0
# 立刻刷新生命祝福；重置等级后剩余经验不保留，避免一升级又连续跳级。
function pit:player/effects
function pit:player/hud
title @s title {"text":"转生成功！","color":"light_purple","bold":true}
title @s subtitle {"text":"等级重置为 1，生命祝福获得提升","color":"gray"}
tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"selector":"@s","color":"light_purple"},{"text":" 完成了第 ","color":"gold"},{"score":{"name":"@s","objective":"pit_prestige"}},{"text":" 次转生！","color":"gold"}]
