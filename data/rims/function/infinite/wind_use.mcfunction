advancement revoke @s only rims:infinite/wind
execute unless entity @s[gamemode=creative] run scoreboard players set @s inf_last 20
# 1) 用「脚部 + 视线 1 格」的 marker 差值算方向（纯视线向量，不含身高）
execute positioned ^ ^ ^1 run function rims:util/get_direction_vector
# 2) 在眼睛高度生成，Motion 用上一步的方向向量
data modify storage generic:data arg.entity set value {id:"wind_charge",nbt:{}}
data modify storage generic:data arg.entity.nbt.Motion set from storage generic:data output.direction_vector
execute at @s anchored eyes run function rims:util/summon/default with storage generic:data arg.entity
