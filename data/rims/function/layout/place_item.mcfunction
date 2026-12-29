# 调用前设置 work.{uid, kit, key, def, item, count}；目标槽位空闲时直接放入，冲突时回退 give 防丢物
function rims:layout/resolve with storage rims:layout work
scoreboard players set #placed rims_layout 0
function rims:layout/_place_item with storage rims:layout work
