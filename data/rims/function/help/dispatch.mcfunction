# 把 /trigger 的数值分发到对应索引页（玩家点击或手输都会走这里）
execute if score @s rims_help matches 1 run function rims:help
execute if score @s rims_help matches 2 run function rims:help/zonez
execute if score @s rims_help matches 3 run function rims:help/opencase
execute if score @s rims_help matches 4 run function rims:help/core
