data modify storage rims:layout work.offhand.Slot set value 0b
data modify entity @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..,limit=1,sort=nearest] Items set value []
data modify entity @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..,limit=1,sort=nearest] Items append from storage rims:layout work.offhand
item replace entity @s weapon.offhand from entity @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..,limit=1,sort=nearest] container.0
