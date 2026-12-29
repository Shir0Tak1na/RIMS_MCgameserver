# 将 #slot rims_layout（0..35）转为 hotbar.0..8 或 inventory.0..26 写入 work.slot_name
execute if score #slot rims_layout matches 0..8 store result storage rims:layout work.idx int 1 run scoreboard players get #slot rims_layout
execute if score #slot rims_layout matches 0..8 run function rims:layout/_slot_hotbar with storage rims:layout work
execute if score #slot rims_layout matches 9..35 run scoreboard players operation #inv_i rims_layout = #slot rims_layout
execute if score #slot rims_layout matches 9..35 run scoreboard players remove #inv_i rims_layout 9
execute if score #slot rims_layout matches 9..35 store result storage rims:layout work.idx int 1 run scoreboard players get #inv_i rims_layout
execute if score #slot rims_layout matches 9..35 run function rims:layout/_slot_inv with storage rims:layout work
