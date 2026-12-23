execute in swon:arena run time set midnight
execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
execute if score #event_tier swon_tmp matches 1 run difficulty easy
execute if score #event_tier swon_tmp matches 2 run difficulty normal
execute if score #event_tier swon_tmp matches 3.. run difficulty hard
