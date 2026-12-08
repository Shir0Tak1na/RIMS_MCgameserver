# 深度上限内没找到有顶空腔（平地/山体）：把点位升回原来那格地表
execute store result storage opencase:lscan d int 1 run scoreboard players get @s loot_scan
function opencase:loot/scan_up with storage opencase:lscan
tag @s remove lscan
