# 调用前设置 work.{uid, kit, key, def, loot}；目标槽位空闲时 loot replace，冲突时回退 loot give
function rims:layout/resolve with storage rims:layout work
scoreboard players set #placed rims_layout 0
function rims:layout/_place_loot with storage rims:layout work
