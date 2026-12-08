# 沿视线扔出带标记的鸡蛋，轨迹由 tick 函数铺砖
data modify storage generic:data arg.nbt set value {Tags:["rims_pave_egg"]}
data modify storage generic:data arg.id set value "egg"
execute at @s positioned ^ ^ ^1 run function rims:util/summon/projectile/shoot_in_direction with storage generic:data arg
execute at @s run playsound minecraft:entity.egg.throw player @s ~ ~ ~ 1 1
