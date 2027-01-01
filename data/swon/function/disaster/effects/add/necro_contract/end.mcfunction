execute as @a[tag=swon_necro_pending] run gamemode spectator @s
execute as @a[tag=swon_necro_pending] run scoreboard players remove #pending swon_tmp 1
execute as @a[tag=swon_necro_pending] run scoreboard players add #elim swon_tmp 1
tag @a[tag=swon_necro_pending] add swon_eliminated
tag @a[tag=swon_necro_pending] remove trace_on
tag @a[tag=swon_necro_pending] remove swon_necro_pending
data modify storage rims:gr req set value {rule:"immediate_respawn",owner:"swon_necro"}
function rims:gamerule/release with storage rims:gr req
