# 建造 6×6 区块地图（位于 duel:arena，范围 x/z=-48..47, y=48..128）
# 原版结构方块单块上限 48×48×48，因此 96×96（6×6 区块）按 2×2 四象限各存一个 48×48 结构最稳妥：
#   place template duel:<名>_nw -48 60 -48
#   place template duel:<名>_ne 0 60 -48
#   place template duel:<名>_sw -48 60 0
#   place template duel:<名>_se 0 60 0
execute unless score #map duel_tmp matches 999 run return 0
fill -12 63 -12 12 63 12 minecraft:bedrock
fill -12 64 -12 12 64 12 minecraft:stone
scoreboard players set #build_ok duel_tmp 1
return 1
