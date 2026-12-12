# 计算 RPG 火球方向：眼睛到视线前方 1 格
execute store result score x1 var run data get entity @s Pos[0] 1000
execute store result score y1 var run data get entity @s Pos[1] 1000
scoreboard players add y1 var 1620
execute store result score z1 var run data get entity @s Pos[2] 1000

execute at @s anchored eyes positioned ^ ^ ^1 run summon marker ~ ~ ~ {Tags:["rpg_tip"]}
execute store result score x2 var run data get entity @e[tag=rpg_tip,limit=1,sort=nearest] Pos[0] 1000
execute store result score y2 var run data get entity @e[tag=rpg_tip,limit=1,sort=nearest] Pos[1] 1000
execute store result score z2 var run data get entity @e[tag=rpg_tip,limit=1,sort=nearest] Pos[2] 1000
kill @e[tag=rpg_tip]

scoreboard players operation x2 var -= x1 var
scoreboard players operation y2 var -= y1 var
scoreboard players operation z2 var -= z1 var

# 加快火球初速：方向向量整体 ×2
scoreboard players set #rpg_speed safe_zone 2
scoreboard players operation x2 var *= #rpg_speed safe_zone
scoreboard players operation y2 var *= #rpg_speed safe_zone
scoreboard players operation z2 var *= #rpg_speed safe_zone

data modify storage generic:data output.direction_vector set value [0d,0d,0d]
execute store result storage generic:data output.direction_vector[0] double 0.001 run scoreboard players get x2 var
execute store result storage generic:data output.direction_vector[1] double 0.001 run scoreboard players get y2 var
execute store result storage generic:data output.direction_vector[2] double 0.001 run scoreboard players get z2 var
