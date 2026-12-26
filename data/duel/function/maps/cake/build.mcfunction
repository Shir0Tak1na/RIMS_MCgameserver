# Map 4：cake（单块 48×15×48 结构居中放置于 -24 60 -24，蛋糕本体位于 y=64..69）
execute unless score #map duel_tmp matches 4 run return 0
place template duel:cake -24 60 -24
scoreboard players set #build_ok duel_tmp 1
return 1
