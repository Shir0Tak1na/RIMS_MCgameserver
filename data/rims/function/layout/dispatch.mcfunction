# 分发玩家 /trigger rims_layout_cmd 请求
execute if score @s rims_layout_cmd matches 1 run function rims:layout/open
execute if score @s rims_layout_cmd matches 10 run function rims:layout/edit_bridge
execute if score @s rims_layout_cmd matches 21 run function rims:layout/edit_duel_classic
execute if score @s rims_layout_cmd matches 23 run function rims:layout/edit_duel_builduhc
execute if score @s rims_layout_cmd matches 24 run function rims:layout/edit_duel_archer
execute if score @s rims_layout_cmd matches 25 run function rims:layout/edit_duel_crossbow
execute if score @s rims_layout_cmd matches 90 run function rims:layout/save
execute if score @s rims_layout_cmd matches 91 run function rims:layout/reset
execute if score @s rims_layout_cmd matches 92 run function rims:layout/cancel
