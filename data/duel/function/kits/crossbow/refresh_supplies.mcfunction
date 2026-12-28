# 刷新单个选手（@s）的消耗品：3 颗珍珠 + 5 个筑墙砖 + 3 个金苹果
clear @s minecraft:ender_pearl
clear @s minecraft:golden_apple
clear @s minecraft:nether_brick[minecraft:custom_data~{id:"rims:wall_brick"}]
give @s minecraft:golden_apple 3
give @s minecraft:ender_pearl 3
loot give @s loot pubb:item/wall_brick
loot give @s loot pubb:item/wall_brick
loot give @s loot pubb:item/wall_brick
loot give @s loot pubb:item/wall_brick
loot give @s loot pubb:item/wall_brick
