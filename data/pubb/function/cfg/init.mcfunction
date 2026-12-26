# 配置默认值：单位统一为「秒」，只在缺失或明显是旧 tick 值时写入
scoreboard objectives add rims_cfg dummy "RIMS Config"
scoreboard players set #20 rims_cfg 20
execute unless score cfg_lobby rims_cfg matches 1.. run scoreboard players set cfg_lobby rims_cfg 60
execute if score cfg_lobby rims_cfg matches 181.. run scoreboard players set cfg_lobby rims_cfg 60
# 报名/候场人数门槛：默认至少 2 人、最多 100 人（单人调试仍可用 pubb:game/run 直开）
execute unless score min_players rims_cfg matches 1.. run scoreboard players set min_players rims_cfg 2
execute unless score max_players rims_cfg matches 1.. run scoreboard players set max_players rims_cfg 100
execute unless score cfg_prep rims_cfg matches 1.. run scoreboard players set cfg_prep rims_cfg 60
execute if score cfg_prep rims_cfg matches 181.. run scoreboard players set cfg_prep rims_cfg 60
execute unless score cfg_p1 rims_cfg matches 1.. run scoreboard players set cfg_p1 rims_cfg 120
execute if score cfg_p1 rims_cfg matches 301.. run scoreboard players set cfg_p1 rims_cfg 120
execute unless score cfg_p2 rims_cfg matches 1.. run scoreboard players set cfg_p2 rims_cfg 90
execute if score cfg_p2 rims_cfg matches 301.. run scoreboard players set cfg_p2 rims_cfg 90
execute unless score cfg_p3 rims_cfg matches 1.. run scoreboard players set cfg_p3 rims_cfg 60
execute if score cfg_p3 rims_cfg matches 301.. run scoreboard players set cfg_p3 rims_cfg 60
execute unless score cfg_p4 rims_cfg matches 1.. run scoreboard players set cfg_p4 rims_cfg 30
execute if score cfg_p4 rims_cfg matches 301.. run scoreboard players set cfg_p4 rims_cfg 30
execute unless score cfg_s0 rims_cfg matches 1.. run scoreboard players set cfg_s0 rims_cfg 45
execute if score cfg_s0 rims_cfg matches 181.. run scoreboard players set cfg_s0 rims_cfg 45
execute unless score cfg_s1 rims_cfg matches 1.. run scoreboard players set cfg_s1 rims_cfg 45
execute if score cfg_s1 rims_cfg matches 181.. run scoreboard players set cfg_s1 rims_cfg 45
execute unless score cfg_s2 rims_cfg matches 1.. run scoreboard players set cfg_s2 rims_cfg 45
execute if score cfg_s2 rims_cfg matches 181.. run scoreboard players set cfg_s2 rims_cfg 45
execute unless score cfg_s3 rims_cfg matches 1.. run scoreboard players set cfg_s3 rims_cfg 60
execute if score cfg_s3 rims_cfg matches 181.. run scoreboard players set cfg_s3 rims_cfg 60
execute unless score cfg_s4 rims_cfg matches 1.. run scoreboard players set cfg_s4 rims_cfg 60
execute if score cfg_s4 rims_cfg matches 181.. run scoreboard players set cfg_s4 rims_cfg 60
execute unless score cfg_loot rims_cfg matches 1.. run scoreboard players set cfg_loot rims_cfg 100
execute if score cfg_loot rims_cfg matches 301.. run scoreboard players set cfg_loot rims_cfg 100
execute unless score cfg_tier1 rims_cfg matches 10..90 run scoreboard players set cfg_tier1 rims_cfg 60
execute unless score cfg_tier2 rims_cfg matches 20..99 run scoreboard players set cfg_tier2 rims_cfg 90
execute unless score cfg_drop rims_cfg matches 0..1 run scoreboard players set cfg_drop rims_cfg 1
execute unless score cfg_init rims_cfg matches 1 run scoreboard players set cfg_drop rims_cfg 1
execute unless score cfg_init rims_cfg matches 1 run scoreboard players set cfg_init rims_cfg 1
function pubb:cfg/clamp
execute unless score cfg_roof rims_cfg matches 0..100 run scoreboard players set cfg_roof rims_cfg 50
execute unless score cfg_roof_d rims_cfg matches 1..16 run scoreboard players set cfg_roof_d rims_cfg 12
execute unless score cfg_air_r rims_cfg matches 20..100 run scoreboard players set cfg_air_r rims_cfg 70
execute unless score cfg_a1on rims_cfg matches 0..1 run scoreboard players set cfg_a1on rims_cfg 1
execute unless score cfg_a1p rims_cfg matches 10..90 run scoreboard players set cfg_a1p rims_cfg 67
execute unless score cfg_a2on rims_cfg matches 0..1 run scoreboard players set cfg_a2on rims_cfg 1
execute unless score cfg_a2p rims_cfg matches 10..90 run scoreboard players set cfg_a2p rims_cfg 67
execute unless score cfg_a3on rims_cfg matches 0..1 run scoreboard players set cfg_a3on rims_cfg 1
execute unless score cfg_a3p rims_cfg matches 10..90 run scoreboard players set cfg_a3p rims_cfg 67
execute unless score cfg_a4on rims_cfg matches 0..1 run scoreboard players set cfg_a4on rims_cfg 1
execute unless score cfg_a4p rims_cfg matches 10..90 run scoreboard players set cfg_a4p rims_cfg 67
execute unless score cfg_bd1 rims_cfg matches 0..1000 run scoreboard players set cfg_bd1 rims_cfg 25
execute unless score cfg_bd2 rims_cfg matches 0..1000 run scoreboard players set cfg_bd2 rims_cfg 50
execute unless score cfg_bd3 rims_cfg matches 0..1000 run scoreboard players set cfg_bd3 rims_cfg 75
execute unless score cfg_bd4 rims_cfg matches 0..1000 run scoreboard players set cfg_bd4 rims_cfg 100
execute unless score cfg_bd5 rims_cfg matches 0..1000 run scoreboard players set cfg_bd5 rims_cfg 200
