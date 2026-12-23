execute as @a[tag=swon_necro_pending] run gamemode spectator @s
tag @a[tag=swon_necro_pending] add swon_eliminated
tag @a[tag=swon_necro_pending] remove trace_on
tag @a[tag=swon_necro_pending] remove swon_necro_pending
execute if score #old_immediate swon_tmp matches 1 run gamerule immediate_respawn true
execute if score #old_immediate swon_tmp matches 0 run gamerule immediate_respawn false
