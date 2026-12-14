# 单个标记往下沉，直到「脚下不再是空气」：水面、半砖、台阶、栅栏、花草、雪层、树叶都算地表
# 由 scatter_one 调用，同一 tick 内递归完成（从 y=320 沉到地表约 200 层，和空投的 carepackage/scan 同一套写法）
scoreboard players add @s loot_scan 1
# 深度保护：正常地形 200 层内一定停住，冲过 400 层说明脚下全是空气，就地放弃
execute if score @s loot_scan matches 400.. run return 0
execute at @s unless block ~ ~-1 ~ #minecraft:air run return 0
execute at @s run tp @s ~ ~-1 ~
function opencase:loot/sink
