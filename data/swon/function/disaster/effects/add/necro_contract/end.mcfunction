execute as @a[tag=swon_necro_pending] run gamemode spectator @s
tag @a[tag=swon_necro_pending] add swon_eliminated
tag @a[tag=swon_necro_pending] remove trace_on
tag @a[tag=swon_necro_pending] remove swon_necro_pending
data modify storage rims:gr req set value {rule:"immediate_respawn",owner:"swon_necro"}
function rims:gamerule/release with storage rims:gr req
