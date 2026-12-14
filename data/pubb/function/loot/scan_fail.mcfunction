# 深度上限内没找到有顶空腔（平地/山体）：把点位升回原来那格地表
execute store result storage pubb:loot_lscan d int 1 run scoreboard players get @s loot_scan
function pubb:loot/scan_up with storage pubb:loot_lscan
tag @s remove lscan
