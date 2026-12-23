execute store result storage swon:runtime link.amount double 0.01 run scoreboard players get #link_amount swon_tmp
execute as @a[tag=swon_alive] unless score @s trace_id = #swon_victim swon_id run tag @s add swon_link_guard
function swon:disaster/player_attack/sync_damage_apply with storage swon:runtime link
tag @a[tag=swon_link_guard] remove swon_link_guard
