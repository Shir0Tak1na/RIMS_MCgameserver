data modify storage rims:layout work.slot_name set value "weapon.offhand"
data modify storage rims:layout work.key set from entity @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..,limit=1,sort=nearest] Items[0].components."minecraft:custom_data".rims_layout_key
function rims:layout/_put_map with storage rims:layout work
