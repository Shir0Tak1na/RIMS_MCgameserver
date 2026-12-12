# 终局空投：每次在 3x3 DM 内随机选一个格子投放，不再固定圈心
# 空投高度 320 = 主世界最高可放置方块 319 + 1（让威胁从世界顶部落下）
# 权重：TNT / 蓝凋零头 / 龙息各 20，其余五种各 8（总 100）
function rims:final_target
execute store result score #rw safe_zone run random value 1..100
execute if score #rw safe_zone matches 1..20 run function rims:final_tnt with storage rims:final
execute if score #rw safe_zone matches 21..40 run function rims:final_skull with storage rims:final
execute if score #rw safe_zone matches 41..60 run function rims:final_dragon with storage rims:final
execute if score #rw safe_zone matches 61..68 run function rims:final_wither with storage rims:final
execute if score #rw safe_zone matches 69..76 run function rims:final_ghast with storage rims:final
execute if score #rw safe_zone matches 77..84 run function rims:final_harm with storage rims:final
execute if score #rw safe_zone matches 85..92 run function rims:final_wither_skull with storage rims:final
execute if score #rw safe_zone matches 93..100 run function rims:final_levitation with storage rims:final
# 间隔由 final_tick 在 60 秒内从 160t 线性压到 20t
execute store result storage rims:final t int 1 run scoreboard players get #final_interval safe_zone
function rims:final_schedule with storage rims:final
