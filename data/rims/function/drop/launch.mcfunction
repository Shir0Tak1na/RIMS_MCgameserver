# 起飞前最后一次清空：大厅 3 秒/末影箱/掉落物都可能夹带
gamemode survival @a
clear @a
clear @a minecraft:elytra
execute as @a run data modify entity @s EnderItems set value []
effect clear @a
xp set @a 0 levels
xp add @a 30 levels
function rims:game/kit
execute as @a[gamemode=!spectator] run function rims:drop/equip

# 起飞：打标记、随机撒到地图上空、开 2 秒落地豁免
tag @a[gamemode=!spectator] add skydiving
scoreboard players set drop_grace rims_drop 40
scoreboard players set drop_active rims_drop 1
execute as @a[tag=skydiving] at @s run function rims:drop/scatter
# 空投期间给饱和：不让跳跃/冲刺消耗饥饿，落地由 rims:drop/land 清掉
effect give @a[gamemode=!spectator] minecraft:saturation 10 0 true
title @a subtitle {"text":"空格开伞 / 右键烟花加速","color":"aqua"}
title @a title {"text":"GO!","color":"green","bold":true}
