# 建造地图（在 duel:arena 执行，位于 x/z=-24..24, y=54..96 内；支持 place template 或 fill）
# 若用结构方块保存为 data/duel/structure/<名字>.nbt，直接一行：
#   place template duel:<名字> -16 63 -16
execute unless score #map duel_tmp matches 999 run return 0
fill -12 63 -12 12 63 12 minecraft:bedrock
fill -12 64 -12 12 64 12 minecraft:stone
scoreboard players set #build_ok duel_tmp 1
return 1
