scoreboard players set #event_running swon_tmp 0
scoreboard players add #event_clock swon_tmp 1
execute if score #event_clock swon_tmp matches 20.. run scoreboard players set #event_clock swon_tmp 0
function swon:disaster/movement_tick
execute store result score #event_count swon_tmp run data get storage swon:runtime active
scoreboard players set #event_index swon_tmp 0
function swon:disaster/tick_loop
# 三级周期伤害共用 120 tick 周期：I 每 60、II 每 40、III 每 20 tick；放在事件处理后，0 时先结算再前进
scoreboard players add #damage_clock swon_tmp 1
execute if score #damage_clock swon_tmp matches 120.. run scoreboard players set #damage_clock swon_tmp 0
