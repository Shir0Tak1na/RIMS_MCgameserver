# 单点一次下沉：先把标记挪到下一格，再在新位置判断是不是「有顶空腔」
# 注意：函数里 tp 之后 `~` 仍指函数入口的位置，所以每条方块检查都必须 execute at @s 重新取位
execute in pubb:arena run tp @s ~ ~-1 ~
scoreboard players add @s loot_scan 1
# 本格必须能放箱子：空气 / 能被箱子盖掉的花草都要；水、岩浆不行（箱子不埋水里）
execute at @s unless block ~ ~ ~ #minecraft:replaceable run return 0
execute at @s if block ~ ~ ~ minecraft:water run return 0
execute at @s if block ~ ~ ~ minecraft:lava run return 0
# 支撑面（下方一格）：只要不是空气就行 —— 水面、雪层、半砖、台阶、栅栏、花草、冰面都算地表。
# 唯一仍然排除的是树叶：下沉是为了找树冠/屋顶下的空腔，箱子不该停在树叶上
execute at @s if block ~ ~-1 ~ #minecraft:air run return 0
execute at @s if block ~ ~-1 ~ #minecraft:leaves run return 0
# 头顶留一格：上方一格也得能放下箱子（不能是实心天花板/水）
execute at @s unless block ~ ~1 ~ #minecraft:replaceable run return 0
execute at @s if block ~ ~1 ~ minecraft:water run return 0
execute at @s if block ~ ~1 ~ minecraft:lava run return 0
# 对齐到方块角：箱子、光框、兜底检查都按同一格算
execute at @s align xyz run tp @s ~ ~ ~
# 通过：停在这一格，等 place_all 统一放箱
tag @s remove lscan
tag @s add lscan_ok
scoreboard players add #lscan_ok rims_game 1
