# 单点一次下沉：先把标记挪到下一格，再在新位置判断是不是「有顶空腔」
# 注意：函数里 tp 之后 `~` 仍指函数入口的位置，所以每条方块检查都必须 execute at @s 重新取位
tp @s ~ ~-1 ~
scoreboard players add @s loot_scan 1
# 地板：可替换方块（空气/水/草丛）不能当地板，否则箱子会悬空
execute at @s if block ~ ~-1 ~ #minecraft:replaceable run return 0
# 树叶当地板也算悬空：继续下沉，箱子落在树冠下真正的地面上
execute at @s if block ~ ~-1 ~ #minecraft:leaves run return 0
# 本格：必须是可替换方块，且不能是水/岩浆（箱子不埋水里）
execute at @s unless block ~ ~ ~ #minecraft:replaceable run return 0
execute at @s if block ~ ~ ~ minecraft:water run return 0
execute at @s if block ~ ~ ~ minecraft:lava run return 0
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
