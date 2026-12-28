# 地图模板（占位编号 999，不登记到标签）：复制整目录后把 999 改成新编号（从 3 起递增）
execute unless score #map duel_tmp matches 999 run return 0
scoreboard players set #map_ok duel_tmp 1
scoreboard players set #fall_y duel_tmp 55
data modify storage duel:data map_name set value "模板地图"
