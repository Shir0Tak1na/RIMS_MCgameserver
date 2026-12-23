execute store result score #event_tier swon_tmp run data get storage swon:runtime current.tier
execute unless score #event_clock swon_tmp matches 0 run return 0
scoreboard players add #deathstar_clock swon_tmp 1
execute if score #event_tier swon_tmp matches 1 if score #deathstar_clock swon_tmp matches 7.. run function swon:disaster/effects/main/death_star/pulse
execute if score #event_tier swon_tmp matches 2 if score #deathstar_clock swon_tmp matches 5.. run function swon:disaster/effects/main/death_star/pulse
execute if score #event_tier swon_tmp matches 3.. if score #deathstar_clock swon_tmp matches 3.. run function swon:disaster/effects/main/death_star/pulse
