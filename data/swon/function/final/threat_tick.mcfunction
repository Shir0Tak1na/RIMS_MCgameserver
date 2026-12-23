# 每 tick 把投放间隔从 160t 压到 20t（8 秒 → 1 秒）
execute unless score #state swon_state matches 4 run return 0
scoreboard players add #threat_elapsed swon_tmp 1
scoreboard players operation #threat_tmp swon_tmp = #threat_elapsed swon_tmp
scoreboard players operation #threat_tmp swon_tmp *= #threat_140 swon_tmp
scoreboard players operation #threat_tmp swon_tmp /= #threat_1200 swon_tmp
scoreboard players operation #threat_interval swon_tmp = #threat_160 swon_tmp
scoreboard players operation #threat_interval swon_tmp -= #threat_tmp swon_tmp
execute if score #threat_interval swon_tmp matches ..20 run scoreboard players set #threat_interval swon_tmp 20
schedule function swon:final/threat_tick 1t
