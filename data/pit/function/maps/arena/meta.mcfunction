# 经典天坑（地图编号 1）：五层环形坑。由 #pit:map/meta 在建场前调用；meta 只写计分板，不操作世界。
execute unless score #map pit_tmp matches 1 run return 0
scoreboard players set #map_ok pit_tmp 1
# 活动玩家允许范围 y=-11..79（x/z=-56..56 由核心固定，worldborder ±57 仍是外部硬边界）。
scoreboard players set #min_y pit_tmp -11
scoreboard players set #max_y pit_tmp 79
