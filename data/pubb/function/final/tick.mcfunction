# 终局空投计时：180 秒内把间隔从 160t 线性压到 20t（8 秒 -> 1 秒）
execute if score state rims_game matches 0 run return 0
scoreboard players add #final_elapsed safe_zone 1
scoreboard players operation #final_tmp safe_zone = #final_elapsed safe_zone
scoreboard players operation #final_tmp safe_zone *= #final_140 safe_zone
scoreboard players operation #final_tmp safe_zone /= #final_3600 safe_zone
scoreboard players operation #final_interval safe_zone = #final_160 safe_zone
scoreboard players operation #final_interval safe_zone -= #final_tmp safe_zone
execute if score #final_interval safe_zone matches ..20 run scoreboard players set #final_interval safe_zone 20
schedule function pubb:final/tick 1t
