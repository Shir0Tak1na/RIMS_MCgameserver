advancement revoke @s only pubb:infinite/wind
execute unless entity @s[gamemode=creative] run scoreboard players set @s inf_wind 20
# 1) 用同一个眼睛锚点的 marker 差值算方向（纯视线向量，不用 Pos，不受脚底/潜行视高影响）
execute positioned ^ ^ ^1 run function rims:util/get_direction_vector
# 2) 在眼睛高度生成一颗普通风弹（保留强力击退）
data modify storage generic:data arg.entity set value {id:"wind_charge",nbt:{}}
data modify storage generic:data arg.entity.nbt.Motion set from storage generic:data output.direction_vector
execute at @s anchored eyes run function rims:util/summon/default with storage generic:data arg.entity
