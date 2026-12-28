# Map 4：cake（单块 48×15×48 结构居中放置于 -24 60 -24，蛋糕本体位于 y=64..69）
execute unless score #map duel_tmp matches 4 run return 0
execute store success score #piece_ok duel_tmp run place template duel:cake -24 60 -24
execute unless score #piece_ok duel_tmp matches 1 run return 0
execute unless block -7 69 -1 minecraft:lime_wool run return 0
execute unless block 6 69 0 minecraft:lime_wool run return 0
scoreboard players set #build_ok duel_tmp 1
return 1
