execute if score #event_tier swon_tmp matches 1 store result score #meteor_roll swon_tmp run random value 1..2
execute if score #event_tier swon_tmp matches 2 store result score #meteor_roll swon_tmp run random value 1..5
execute if score #event_tier swon_tmp matches 3.. store result score #meteor_roll swon_tmp run random value 1..3
execute if score #event_tier swon_tmp matches 1 if score #meteor_roll swon_tmp matches 1 run scoreboard players set #meteor_fire swon_tmp 1
execute if score #event_tier swon_tmp matches 1 if score #meteor_roll swon_tmp matches 2 run scoreboard players set #meteor_fire swon_tmp 0
execute if score #event_tier swon_tmp matches 2 if score #meteor_roll swon_tmp matches ..3 run scoreboard players set #meteor_fire swon_tmp 1
execute if score #event_tier swon_tmp matches 2 if score #meteor_roll swon_tmp matches 4.. run scoreboard players set #meteor_fire swon_tmp 0
execute if score #event_tier swon_tmp matches 3.. if score #meteor_roll swon_tmp matches ..2 run scoreboard players set #meteor_fire swon_tmp 1
execute if score #event_tier swon_tmp matches 3.. if score #meteor_roll swon_tmp matches 3.. run scoreboard players set #meteor_fire swon_tmp 0
execute if score #event_tier swon_tmp matches 1 run data modify storage swon:runtime current.power set value 5
execute if score #event_tier swon_tmp matches 2 run data modify storage swon:runtime current.power set value 7
execute if score #event_tier swon_tmp matches 3.. run data modify storage swon:runtime current.power set value 9
function swon:disaster/random_point
function swon:disaster/effects/main/meteor/drop with storage swon:runtime current
