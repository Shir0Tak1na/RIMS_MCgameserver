$data modify storage swon:runtime current set from storage swon:runtime active[$(index)]
execute store result score #event_expire swon_tmp run data get storage swon:runtime current.expires
# 竞技模式附加刑和条款无论来源均只持续当前阶段，包括旧对局与手动计划中的持久条目
execute if score cfg_mode swon_cfg matches 2 if data storage swon:runtime current{cat:"add"} run scoreboard players operation #event_expire swon_tmp = #phase swon_phase
execute if score cfg_mode swon_cfg matches 2 if data storage swon:runtime current{cat:"clause"} run scoreboard players operation #event_expire swon_tmp = #phase swon_phase
execute if score #event_expire swon_tmp <= #phase swon_phase run function swon:disaster/end_phase_entry_go with storage swon:runtime current
execute unless score #event_expire swon_tmp <= #phase swon_phase run data modify storage swon:runtime keep append from storage swon:runtime current
