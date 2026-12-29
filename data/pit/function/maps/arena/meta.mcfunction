# 经典天坑（地图编号 1）：五层环形坑。由 #pit:map/meta 在建场前调用；meta 只写计分板，不操作世界。
execute unless score #map pit_tmp matches 1 run return 0
scoreboard players set #map_ok pit_tmp 1
# 地图范围元数据（仅记录，不强制）：y=-11..79；核心不限制玩家高度，也不设置世界边界。
scoreboard players set #min_y pit_tmp -11
scoreboard players set #max_y pit_tmp 79
