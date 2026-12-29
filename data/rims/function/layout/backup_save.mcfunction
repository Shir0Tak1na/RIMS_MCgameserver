# 无损备份 @s 的快捷栏/背包（Inventory）与副手（经由同 tick 临时矿车中转，兼容 26.3 副手存储格式）
function rims:layout/_backup_save_inv with storage rims:layout work
execute at @s run summon minecraft:chest_minecart ~ ~ ~ {Tags:["rims_layout_tmp"],Invulnerable:1b,NoGravity:1b}
execute at @s run item replace entity @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..,limit=1,sort=nearest] container.0 from entity @s weapon.offhand
execute at @s if data entity @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..,limit=1,sort=nearest] Items[0] run function rims:layout/_backup_save_offhand with storage rims:layout work
execute at @s run data modify entity @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..,limit=1,sort=nearest] Items set value []
execute at @s run kill @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..]
