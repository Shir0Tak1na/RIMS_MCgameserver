# 救援平台：脚下留 2 格缓冲（y-1、y-2 为空）
# 第一层（落点面）5×5 在 y-3，第二层 3×3 在 y-4；只替换可替换方块，不破坏已有建筑
execute at @s align xyz run fill ~-2 ~-3 ~-2 ~2 ~-3 ~2 minecraft:slime_block replace #minecraft:replaceable
execute at @s align xyz run fill ~-1 ~-4 ~-1 ~1 ~-4 ~1 minecraft:slime_block replace #minecraft:replaceable
execute at @s run playsound minecraft:block.slime_block.place player @s ~ ~ ~ 1 1
execute at @s run particle minecraft:item_slime ~ ~-3 ~ 0.8 0.5 0.8 0.02 25 normal
