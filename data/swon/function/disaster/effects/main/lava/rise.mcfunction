# 每 2 秒上升 1 格：非空气→岩浆块（I/II）、空气→岩浆（所有等级），III 整层岩浆
# 顺序不能反：先把本层非空气转成岩浆块，再用 keep 把剩下的空气填成岩浆
scoreboard players set #lava_clock swon_tmp 0
execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
execute store result storage swon:runtime layer.y int 1 run scoreboard players get #lava_y swon_tmp
# 整层替换可能让附着方块或容器产生掉落物；只清除本次转换新生成的物品，保留已有掉落物
execute in swon:arena run tag @e[type=minecraft:item,distance=0..] add swon_lava_existing_item
execute if score #lava_y swon_tmp matches -64..319 if score #event_tier swon_tmp matches 1..2 run function swon:disaster/effects/main/lava/fill_magma with storage swon:runtime layer
execute if score #lava_y swon_tmp matches -64..319 if score #event_tier swon_tmp matches 1..2 run function swon:disaster/effects/main/lava/fill_lava with storage swon:runtime layer
execute if score #lava_y swon_tmp matches -64..319 if score #event_tier swon_tmp matches 3.. run function swon:disaster/effects/main/lava/fill_all_lava with storage swon:runtime layer
execute in swon:arena run kill @e[type=minecraft:item,tag=!swon_lava_existing_item,distance=0..]
execute in swon:arena run tag @e[type=minecraft:item,tag=swon_lava_existing_item,distance=0..] remove swon_lava_existing_item
scoreboard players add #lava_y swon_tmp 1
