# Map 3：river1（四象限 48×33×48 结构拼接，覆盖 x/z=-48..47, y=60..92）
execute unless score #map duel_tmp matches 3 run return 0
place template duel:river1_nw -48 60 -48
place template duel:river1_ne 0 60 -48
place template duel:river1_sw -48 60 0
place template duel:river1_se 0 60 0
scoreboard players set #build_ok duel_tmp 1
return 1
