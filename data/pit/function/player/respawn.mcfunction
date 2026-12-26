# 以已经点击重生、pit_dead 且 pit_health>=1 的玩家为 @s。
tag @s remove pit_dead
gamemode adventure @s
clear @s
effect clear @s
execute in pit:arena run tp @s 0 -9 0
execute in pit:arena run spreadplayers 0 0 4 18 false @s
execute in pit:arena run spawnpoint @s 0 -9 0
function pit:player/equip
function pit:player/effects
function pit:player/hud
tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"selector":"@s","color":"green"},{"text":" 重返战场！","color":"green"}]
