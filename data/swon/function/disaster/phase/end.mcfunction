data modify storage swon:runtime keep set value []
execute store result score #event_count swon_tmp run data get storage swon:runtime active
scoreboard players set #event_index swon_tmp 0
function swon:disaster/end_phase_loop
data modify storage swon:runtime active set from storage swon:runtime keep
function swon:disaster/event/reconcile_world
# 没有事件还在生效：伤害追溯的原因退回「环境」，免得沿用上一阶段的灾名
execute unless data storage swon:runtime active[0] run data modify storage swon:trace cause set value "环境"
execute unless data storage swon:runtime active[0] run data modify storage swon:trace env set value "环境"
