# 计算 RPG 火球方向 = 「脚下 → 视线前方 1 格」的单位向量
# 修：以前用「脚下 + 1620（1.62 视高）」当基准去和「眼睛 + 视线」相减，
#   只有站直时才恰好等于视线方向；潜行(1.27)、爬行(0.4)、缩小(gnome/蘑菇 scale) 时视高变化，
#   算出来的方向会整体向下偏（1.62 − 实际视高，每格），火箭会往地上扎。
#   现在两端都以脚下为基准，姿势/缩放都不影响方向。
scoreboard objectives add var dummy Var

# 清掉上一次可能残留的取样点，避免 sort=nearest 读到旧标记
execute in pubb:arena run kill @e[tag=rpg_tip]

execute store result score x1 var run data get entity @s Pos[0] 1000
execute store result score y1 var run data get entity @s Pos[1] 1000
execute store result score z1 var run data get entity @s Pos[2] 1000

# 视线前方 1 格：相对脚下取位，和玩家旋转一致，不含视高
execute at @s positioned ^ ^ ^1 run summon marker ~ ~ ~ {Tags:["rpg_tip"]}
execute in pubb:arena run execute store result score x2 var run data get entity @e[tag=rpg_tip,limit=1,sort=nearest] Pos[0] 1000
execute in pubb:arena run execute store result score y2 var run data get entity @e[tag=rpg_tip,limit=1,sort=nearest] Pos[1] 1000
execute in pubb:arena run execute store result score z2 var run data get entity @e[tag=rpg_tip,limit=1,sort=nearest] Pos[2] 1000
execute in pubb:arena run kill @e[tag=rpg_tip]

scoreboard players operation x2 var -= x1 var
scoreboard players operation y2 var -= y1 var
scoreboard players operation z2 var -= z1 var

# 加快火球初速：单位方向向量 ×2 → 2 格/tick
scoreboard players set #rpg_speed safe_zone 2
scoreboard players operation x2 var *= #rpg_speed safe_zone
scoreboard players operation y2 var *= #rpg_speed safe_zone
scoreboard players operation z2 var *= #rpg_speed safe_zone

data modify storage generic:data output.direction_vector set value [0d,0d,0d]
execute store result storage generic:data output.direction_vector[0] double 0.001 run scoreboard players get x2 var
execute store result storage generic:data output.direction_vector[1] double 0.001 run scoreboard players get y2 var
execute store result storage generic:data output.direction_vector[2] double 0.001 run scoreboard players get z2 var
