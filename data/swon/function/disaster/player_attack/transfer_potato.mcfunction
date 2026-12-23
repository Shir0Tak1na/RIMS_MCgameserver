clear @s minecraft:nether_star[minecraft:custom_data~{swon_hot_potato:1b}] 1
tag @s remove swon_hot_carrier
execute as @a[tag=swon_alive] if score @s trace_id = #swon_victim swon_id run function swon:disaster/player_attack/give_potato
