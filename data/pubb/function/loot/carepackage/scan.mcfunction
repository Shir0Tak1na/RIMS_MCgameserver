# 从柱顶往下扫：脚下是可替换方块就继续下降；水/岩浆视作地表边界，停在它上面
# 由 snap_to_ground 调用，一次性递归完成（约 200~300 层）
scoreboard players add @s cp_scan 1
execute if score @s cp_scan matches 400.. run return 0
execute at @s if block ~ ~-1 ~ minecraft:water run return 0
execute at @s if block ~ ~-1 ~ minecraft:lava run return 0
execute at @s unless block ~ ~-1 ~ #minecraft:replaceable run return 0
execute at @s run tp @s ~ ~-1 ~
function pubb:loot/carepackage/scan
