# 以放置羊毛的玩家为 @s 的成就回调：撤回成就以便下次继续触发，再从眼睛沿视线逐步检查新放下的白色羊毛。
advancement revoke @s only fbo:blocks/place
execute unless score #state fbo_state matches 1 run return 0
execute unless dimension fbo:arena run return 0
# 记录本次放置玩家的 Y 边界（-6..+8 格，覆盖 5 格触及距离及玩家身高），用于终局缩小兜底扫描范围。
execute store result score #wy fbo_tmp run data get entity @s Pos[1] 1
scoreboard players operation #wy_lo fbo_tmp = #wy fbo_tmp
scoreboard players remove #wy_lo fbo_tmp 6
execute if score #wy_lo fbo_tmp matches ..-65 run scoreboard players set #wy_lo fbo_tmp -64
execute if score #wy_lo fbo_tmp matches 320.. run scoreboard players set #wy_lo fbo_tmp 319
scoreboard players operation #wy_hi fbo_tmp = #wy fbo_tmp
scoreboard players add #wy_hi fbo_tmp 8
execute if score #wy_hi fbo_tmp matches ..-65 run scoreboard players set #wy_hi fbo_tmp -64
execute if score #wy_hi fbo_tmp matches 320.. run scoreboard players set #wy_hi fbo_tmp 319
execute if score #wool_has_bounds fbo_tmp matches 0 run scoreboard players operation #wool_min_y fbo_tmp = #wy_lo fbo_tmp
execute if score #wool_has_bounds fbo_tmp matches 0 run scoreboard players operation #wool_max_y fbo_tmp = #wy_hi fbo_tmp
execute if score #wool_has_bounds fbo_tmp matches 1 if score #wy_lo fbo_tmp < #wool_min_y fbo_tmp run scoreboard players operation #wool_min_y fbo_tmp = #wy_lo fbo_tmp
execute if score #wool_has_bounds fbo_tmp matches 1 if score #wy_hi fbo_tmp > #wool_max_y fbo_tmp run scoreboard players operation #wool_max_y fbo_tmp = #wy_hi fbo_tmp
scoreboard players set #wool_has_bounds fbo_tmp 1
# 步长 0.05 格、最远 5 格；命中且该格还没有追踪标记时创建标记，避免对同一片羊毛重复计时。
execute anchored eyes positioned ^ ^ ^0.05 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.10 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.15 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.20 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.25 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.30 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.35 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.40 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.45 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.50 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.55 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.60 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.65 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.70 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.75 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.80 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.85 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.90 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^0.95 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.00 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.05 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.10 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.15 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.20 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.25 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.30 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.35 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.40 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.45 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.50 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.55 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.60 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.65 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.70 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.75 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.80 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.85 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.90 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^1.95 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.00 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.05 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.10 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.15 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.20 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.25 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.30 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.35 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.40 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.45 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.50 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.55 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.60 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.65 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.70 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.75 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.80 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.85 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.90 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^2.95 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.00 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.05 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.10 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.15 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.20 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.25 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.30 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.35 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.40 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.45 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.50 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.55 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.60 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.65 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.70 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.75 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.80 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.85 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.90 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^3.95 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.00 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.05 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.10 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.15 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.20 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.25 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.30 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.35 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.40 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.45 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.50 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.55 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.60 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.65 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.70 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.75 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.80 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.85 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.90 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^4.95 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
execute anchored eyes positioned ^ ^ ^5.00 align xyz if block ~ ~ ~ minecraft:white_wool unless entity @e[type=minecraft:marker,tag=fbo_wool_tracked,distance=..0.1] run function fbo:blocks/track_here
