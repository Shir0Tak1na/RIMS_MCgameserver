# 把 /trigger 的数值分发到对应索引页（玩家点击或手输都会走这里）
execute if score @s rims_help matches 1 run function pubb:help
execute if score @s rims_help matches 2 run function pubb:help/zonez
execute if score @s rims_help matches 3 run function pubb:help/opencase
execute if score @s rims_help matches 4 run function pubb:help/core
execute if score @s rims_help matches 5 run function trace:help
