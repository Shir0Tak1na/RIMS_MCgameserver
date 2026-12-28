# Map 2：建造 11×11 悬浮八角 Sumo 平台（y=63..64，四周纯虚空）
execute unless score #map duel_tmp matches 2 run return 0
fill -5 63 -5 5 63 5 minecraft:deepslate_tiles
fill -5 64 -5 5 64 5 minecraft:smooth_sandstone
fill -3 64 -3 3 64 3 minecraft:cut_sandstone
setblock 0 64 0 minecraft:sea_lantern
# 切去四角 2×2 形成八角擂台
fill -5 63 -5 -4 64 -4 minecraft:air
fill 4 63 -5 5 64 -4 minecraft:air
fill -5 63 4 -4 64 5 minecraft:air
fill 4 63 4 5 64 5 minecraft:air
# A / B 出生标点
setblock 0 64 -4 minecraft:light_blue_concrete
setblock 0 64 4 minecraft:red_concrete
execute unless block 0 64 -4 minecraft:light_blue_concrete run return 0
execute unless block 0 64 4 minecraft:red_concrete run return 0
scoreboard players set #build_ok duel_tmp 1
return 1
