execute unless score @s rx_type matches 1..7 run return 0
execute if score @s rx_type matches 1 run particle minecraft:dust{color:[0.10,0.85,1.0],scale:0.95} ~ ~ ~ 0.025 0.025 0.025 0.01 3 normal
execute if score @s rx_type matches 2 run particle minecraft:dust{color:[1.0,0.75,0.08],scale:0.95} ~ ~ ~ 0.025 0.025 0.025 0.01 3 normal
execute if score @s rx_type matches 3 run particle minecraft:dust{color:[1.0,1.0,1.0],scale:1.0} ~ ~ ~ 0.025 0.025 0.025 0.01 3 normal
execute if score @s rx_type matches 4 run particle minecraft:dust{color:[0.72,0.8,0.86],scale:0.95} ~ ~ ~ 0.025 0.025 0.025 0.01 3 normal
execute if score @s rx_type matches 5 run particle minecraft:dust{color:[1.0,0.32,0.02],scale:0.95} ~ ~ ~ 0.025 0.025 0.025 0.01 3 normal
execute if score @s rx_type matches 6 run particle minecraft:dust{color:[0.55,0.15,1.0],scale:0.95} ~ ~ ~ 0.025 0.025 0.025 0.01 3 normal
execute if score @s rx_type matches 7 run particle minecraft:dust{color:[0.45,0.8,1.0],scale:0.95} ~ ~ ~ 0.025 0.025 0.025 0.01 3 normal
