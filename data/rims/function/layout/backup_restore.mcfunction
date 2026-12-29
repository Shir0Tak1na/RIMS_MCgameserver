# 清空预览物品并无损还原 @s 备份的主世界快捷栏/背包/副手
function rims:layout/clear_editable
data remove storage rims:layout work.list
data remove storage rims:layout work.offhand
function rims:layout/_backup_load with storage rims:layout work
execute at @s run summon minecraft:chest_minecart ~ ~ ~ {Tags:["rims_layout_tmp"],Invulnerable:1b,NoGravity:1b}
execute at @s run function rims:layout/_restore_loop
execute at @s if data storage rims:layout work.offhand run function rims:layout/_restore_offhand
execute at @s run data modify entity @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..,limit=1,sort=nearest] Items set value []
execute at @s run kill @e[type=minecraft:chest_minecart,tag=rims_layout_tmp,distance=0..]
function rims:layout/_backup_clear with storage rims:layout work
