# 入场：3 秒准备结束、起跳这一 tick 才把人从主世界拉进场地维度
execute in minecraft:overworld as @a[tag=alive] run execute in pubb:arena run tp @s 0.5 240 0.5
# 起飞前最后一次清空：大厅 3 秒/末影箱/掉落物都可能夹带
# 只清参赛者（alive）：创造 / 旁观是观众，不参与空投、不动背包
execute in pubb:arena run gamemode survival @a[tag=alive]
execute in pubb:arena run clear @a[tag=alive]
execute in pubb:arena run clear @a[tag=alive] minecraft:elytra
execute in pubb:arena run execute as @a[tag=alive] run data modify entity @s EnderItems set value []
execute in pubb:arena run effect clear @a[tag=alive]
execute in pubb:arena run xp set @a[tag=alive] 0 levels
execute in pubb:arena run xp add @a[tag=alive] 30 levels
function pubb:game/kit
execute in pubb:arena run execute as @a[tag=alive] run function pubb:drop/equip

# 起飞：打标记、随机撒到地图上空、开 2 秒落地豁免
execute in pubb:arena run tag @a[tag=alive] add skydiving
scoreboard players set drop_grace rims_drop 40
scoreboard players set drop_active rims_drop 1
execute as @a[tag=skydiving] at @s run function pubb:drop/scatter
# 空投期间给饱和：不让跳跃/冲刺消耗饥饿，落地由 pubb:drop/land 清掉
execute in pubb:arena run effect give @a[tag=alive] minecraft:saturation 10 0 true
title @a subtitle {"text":"空格开伞 / 右键烟花加速","color":"aqua"}
title @a title {"text":"GO!","color":"green","bold":true}
# cue 2：游戏开始（起跳这一 tick 才换维度，延迟 4t 播，避开客户端换维度清音）
function rims:music/pubg_start
