# 沿视线扔出点燃的 TNT：复用 util 的方向向量（与投掷火焰弹同一套）
# 引信 75 tick = 3.75 秒
data modify storage generic:data arg.nbt set value {fuse:75s,Fuse:75s,Tags:["rims_tnt_thrown"]}
data modify storage generic:data arg.id set value "tnt"
# 1.014 ≈ 原 0.78 再提高 30%
execute at @s positioned ^ ^ ^1.014 run function rims:util/summon/projectile/shoot_in_direction with storage generic:data arg
execute as @e[type=minecraft:tnt,tag=rims_tnt_thrown] at @s run function pubb:item/throwable_tnt/launch
execute in pubb:arena run tag @e[type=minecraft:tnt,tag=rims_tnt_thrown] remove rims_tnt_thrown
execute at @s run playsound minecraft:entity.tnt.primed player @s ~ ~ ~ 1 1
