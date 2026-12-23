# 统一三级周期伤害：I/II/III 分别每 60/40/20 tick 到点一次，每次固定造成 1 点伤害
execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
scoreboard players set #damage_interval swon_tmp 60
execute if score #event_tier swon_tmp matches 2 run scoreboard players set #damage_interval swon_tmp 40
execute if score #event_tier swon_tmp matches 3.. run scoreboard players set #damage_interval swon_tmp 20
scoreboard players operation #damage_due swon_tmp = #damage_clock swon_tmp
scoreboard players operation #damage_due swon_tmp %= #damage_interval swon_tmp
execute if score #damage_due swon_tmp matches 0 run return 1
return 0
