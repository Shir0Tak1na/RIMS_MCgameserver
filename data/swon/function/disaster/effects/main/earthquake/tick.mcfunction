execute unless score #event_clock swon_tmp matches 0 run return 0
execute store result score #quake_roll swon_tmp run random value 1..10
execute unless score #quake_roll swon_tmp matches 1 run return 0
execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
execute if score #event_tier swon_tmp matches 1 run function swon:disaster/effects/main/earthquake/one
execute if score #event_tier swon_tmp matches 2 run function swon:disaster/effects/main/earthquake/two
execute if score #event_tier swon_tmp matches 3.. run function swon:disaster/effects/main/earthquake/three
