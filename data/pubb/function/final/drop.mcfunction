# 终局空投：每次在全地图（x/z -120..119）随机选一个格子投放，不再固定圈心
# 空投高度 320 = 主世界最高可放置方块 319 + 1（让威胁从世界顶部落下）
# 权重：TNT / 蓝凋零头 / 龙息各 20，其余五种各 8（总 100）
function pubb:final/target
execute store result score #rw safe_zone run random value 1..100
execute if score #rw safe_zone matches 1..20 run function pubb:final/tnt with storage pubb:final
execute if score #rw safe_zone matches 21..40 run function pubb:final/skull with storage pubb:final
execute if score #rw safe_zone matches 41..60 run function pubb:final/dragon with storage pubb:final
execute if score #rw safe_zone matches 61..68 run function pubb:final/wither with storage pubb:final
execute if score #rw safe_zone matches 69..76 run function pubb:final/ghast with storage pubb:final
execute if score #rw safe_zone matches 77..84 run function pubb:final/harm with storage pubb:final
execute if score #rw safe_zone matches 85..92 run function pubb:final/wither_skull with storage pubb:final
execute if score #rw safe_zone matches 93..100 run function pubb:final/levitation with storage pubb:final
# 间隔由 final_tick 在 180 秒内从 160t 线性压到 20t
execute store result storage pubb:final t int 1 run scoreboard players get #final_interval safe_zone
function pubb:final/schedule with storage pubb:final
