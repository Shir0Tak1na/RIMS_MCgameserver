# 以已经点击重生、pit_dead 且生命值已恢复的玩家为 @s；死亡中的旧身体（Health:0.0f）不在这里处理。
tag @s remove pit_dead
gamemode adventure @s
clear @s
effect clear @s
# 重生落点与出生点由当前地图的 spawn 钩子决定。
execute in pit:arena run function #pit:map/spawn
function pit:player/equip
function pit:player/effects
function pit:player/hud
tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"selector":"@s","color":"green"},{"text":" 重返战场！","color":"green"}]
