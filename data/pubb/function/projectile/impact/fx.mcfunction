# Shared visual feedback for all seven rocket impacts; tint matches the rocket trail.
execute unless score @s rx_type matches 1..7 run return 0
particle minecraft:explosion_emitter ~ ~ ~ 0 0 0 0 1 normal
particle minecraft:end_rod ~ ~ ~ 1.6 1.1 1.6 0.08 42 normal
execute if score @s rx_type matches 1 run particle minecraft:dust{color:[0.10,0.85,1.0],scale:1.5} ~ ~ ~ 1.4 1.0 1.4 0.12 24 normal
execute if score @s rx_type matches 2 run particle minecraft:dust{color:[1.0,0.75,0.08],scale:1.5} ~ ~ ~ 1.4 1.0 1.4 0.12 24 normal
execute if score @s rx_type matches 3 run particle minecraft:dust{color:[1.0,1.0,1.0],scale:1.5} ~ ~ ~ 1.4 1.0 1.4 0.12 24 normal
execute if score @s rx_type matches 4 run particle minecraft:dust{color:[0.72,0.8,0.86],scale:1.5} ~ ~ ~ 1.4 1.0 1.4 0.12 24 normal
execute if score @s rx_type matches 5 run particle minecraft:dust{color:[1.0,0.32,0.02],scale:1.5} ~ ~ ~ 1.4 1.0 1.4 0.12 24 normal
execute if score @s rx_type matches 6 run particle minecraft:dust{color:[0.55,0.15,1.0],scale:1.5} ~ ~ ~ 1.4 1.0 1.4 0.12 24 normal
execute if score @s rx_type matches 7 run particle minecraft:dust{color:[0.45,0.8,1.0],scale:1.5} ~ ~ ~ 1.4 1.0 1.4 0.12 24 normal
