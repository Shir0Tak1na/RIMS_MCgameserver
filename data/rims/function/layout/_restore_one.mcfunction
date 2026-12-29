data modify storage rims:layout work.item set from storage rims:layout work.list[0]
data modify storage rims:layout work.item.Slot set value 0b
data modify entity @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..,limit=1,sort=nearest] Items set value []
data modify entity @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..,limit=1,sort=nearest] Items append from storage rims:layout work.item
function rims:layout/slot_to_name
function rims:layout/_restore_slot with storage rims:layout work
