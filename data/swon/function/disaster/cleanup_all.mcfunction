execute store result score #event_count swon_tmp run data get storage swon:runtime active
scoreboard players set #event_index swon_tmp 0
function swon:disaster/cleanup_loop
data modify storage swon:runtime active set value []
# 终局威胁链与实体一并收掉
schedule clear swon:final/threat_tick
schedule clear swon:final/drop
data modify storage swon:trace cause set value "环境"
data modify storage swon:trace env set value "环境"
function swon:disaster/event/reset_world
