# 为 @s 分配永久整数编号（存于 scoreboard rims_layout），并写入 work.uid
execute unless score @s rims_layout matches 1.. run scoreboard players add #next rims_layout 1
execute unless score @s rims_layout matches 1.. run scoreboard players operation @s rims_layout = #next rims_layout
execute store result storage rims:layout work.uid int 1 run scoreboard players get @s rims_layout
