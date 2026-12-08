# 砖块铺在蛋的下方一格：铺在蛋所在格会让蛋撞进自己刚放的方块里，一格就结束
execute at @s run fill ~ ~-1 ~ ~ ~-1 ~ minecraft:bricks replace #minecraft:replaceable
