# 筑墙砖：按朝向在面前 2 格生成 5 宽 × 4 高的末地石墙
# 底边比脚低 1 格；逐格 setblock 覆盖（空气/水/已有方块都会被换掉），但跳过 bedrock 不破坏世界底层
execute at @s if entity @s[y_rotation=-45..45] run function rims:item/wall_brick/wall_south
execute at @s if entity @s[y_rotation=45..135] run function rims:item/wall_brick/wall_west
execute at @s if entity @s[y_rotation=135..225] run function rims:item/wall_brick/wall_north
execute at @s if entity @s[y_rotation=225..315] run function rims:item/wall_brick/wall_east
execute at @s run playsound minecraft:block.nether_bricks.place player @s ~ ~ ~ 1 1
