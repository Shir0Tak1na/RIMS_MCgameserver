# 缓慢移动中心；未吸入实体被拉近，中心附近实体独立计时 7 秒后抛出
execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
function swon:disaster/bounds
scoreboard players operation #hurricane_min swon_tmp = #hazard_min swon_tmp
scoreboard players operation #hurricane_max swon_tmp = #hazard_max swon_tmp
execute as @e[tag=swon_hurricane,limit=1] store result score #hurricane_x swon_tmp run data get entity @s Pos[0] 1
execute if score #hurricane_x swon_tmp >= #hurricane_max swon_tmp run scoreboard players set #hurricane_dir swon_tmp -1
execute if score #hurricane_x swon_tmp <= #hurricane_min swon_tmp run scoreboard players set #hurricane_dir swon_tmp 1
execute if score #event_tier swon_tmp matches 1 if score #hurricane_dir swon_tmp matches 1 as @e[tag=swon_hurricane] at @s run tp @s ~0.1 ~ ~
execute if score #event_tier swon_tmp matches 1 if score #hurricane_dir swon_tmp matches -1 as @e[tag=swon_hurricane] at @s run tp @s ~-0.1 ~ ~
execute if score #event_tier swon_tmp matches 2 if score #hurricane_dir swon_tmp matches 1 as @e[tag=swon_hurricane] at @s run tp @s ~0.2 ~ ~
execute if score #event_tier swon_tmp matches 2 if score #hurricane_dir swon_tmp matches -1 as @e[tag=swon_hurricane] at @s run tp @s ~-0.2 ~ ~
execute if score #event_tier swon_tmp matches 3.. if score #hurricane_dir swon_tmp matches 1 as @e[tag=swon_hurricane] at @s run tp @s ~0.3 ~ ~
execute if score #event_tier swon_tmp matches 3.. if score #hurricane_dir swon_tmp matches -1 as @e[tag=swon_hurricane] at @s run tp @s ~-0.3 ~ ~
# 已吸入实体跟随中心，不再重复施加拉力
execute as @e[tag=swon_hurricane] at @s run tp @e[tag=swon_hurricane_held,distance=..32] ~ ~1 ~
execute if score #event_tier swon_tmp matches 1 as @a[tag=swon_alive,tag=!swon_hurricane_held] at @s if entity @e[tag=swon_hurricane,distance=..12] facing entity @e[tag=swon_hurricane,limit=1] feet run tp @s ^ ^ ^0.1
execute if score #event_tier swon_tmp matches 2 as @a[tag=swon_alive,tag=!swon_hurricane_held] at @s if entity @e[tag=swon_hurricane,distance=..17] facing entity @e[tag=swon_hurricane,limit=1] feet run tp @s ^ ^ ^0.2
execute if score #event_tier swon_tmp matches 3.. as @a[tag=swon_alive,tag=!swon_hurricane_held] at @s if entity @e[tag=swon_hurricane,distance=..24] facing entity @e[tag=swon_hurricane,limit=1] feet run tp @s ^ ^ ^0.3
execute if score #event_tier swon_tmp matches 1 as @e[type=!minecraft:player,type=!minecraft:marker,tag=!swon_hurricane,tag=!swon_hurricane_held] at @s if dimension swon:arena if entity @e[tag=swon_hurricane,distance=..12] facing entity @e[tag=swon_hurricane,limit=1] feet run tp @s ^ ^ ^0.1
execute if score #event_tier swon_tmp matches 2 as @e[type=!minecraft:player,type=!minecraft:marker,tag=!swon_hurricane,tag=!swon_hurricane_held] at @s if dimension swon:arena if entity @e[tag=swon_hurricane,distance=..17] facing entity @e[tag=swon_hurricane,limit=1] feet run tp @s ^ ^ ^0.2
execute if score #event_tier swon_tmp matches 3.. as @e[type=!minecraft:player,type=!minecraft:marker,tag=!swon_hurricane,tag=!swon_hurricane_held] at @s if dimension swon:arena if entity @e[tag=swon_hurricane,distance=..24] facing entity @e[tag=swon_hurricane,limit=1] feet run tp @s ^ ^ ^0.3
# 到达中心后才开始各自的 140 tick 计时，不再全场统一每 7 秒漂浮
execute as @e[tag=swon_hurricane] at @s run scoreboard players set @e[type=!minecraft:marker,tag=!swon_hurricane_held,distance=..1.5] swon_hurricane 140
execute as @e[tag=swon_hurricane] at @s run tag @e[type=!minecraft:marker,tag=!swon_hurricane_held,distance=..1.5] add swon_hurricane_held
scoreboard players remove @e[tag=swon_hurricane_held] swon_hurricane 1
execute as @e[tag=swon_hurricane_held,scores={swon_hurricane=..0}] at @s run function swon:disaster/effects/main/hurricane/throw
execute as @e[tag=swon_hurricane] at @s run particle minecraft:cloud ~ ~ ~ 1 1 1 0.1 20 force
# 方块以真实掉落物形式卷入，保留方块种类并交给同一套吸入/抛出计时
execute if score #event_clock swon_tmp matches 0 as @e[tag=swon_hurricane] at @s positioned over motion_blocking_no_leaves run fill ~-1 ~-1 ~-1 ~1 ~-1 ~1 minecraft:air destroy
