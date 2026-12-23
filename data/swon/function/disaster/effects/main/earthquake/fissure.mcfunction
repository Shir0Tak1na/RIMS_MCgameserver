# Independent fissure module for the earthquake disaster.
# Macro input: {x:int,z:int}. The caller sets #event_tier and chooses a random point inside the active border.
# Tier I/II/III cut a 1/3/5 block wide, 17 block long ravine through the surface layer.
execute unless score #border_target swon_tmp matches 17.. run return 0
execute store result score #fissure_dir swon_tmp run random value 1..2
$execute if score #event_tier swon_tmp matches 1 if score #fissure_dir swon_tmp matches 1 in swon:arena positioned $(x) 140 $(z) run fill ~ 65 ~-8 ~ 140 ~8 minecraft:air
$execute if score #event_tier swon_tmp matches 1 if score #fissure_dir swon_tmp matches 2 in swon:arena positioned $(x) 140 $(z) run fill ~-8 65 ~ ~8 140 ~ minecraft:air
$execute if score #event_tier swon_tmp matches 2 if score #fissure_dir swon_tmp matches 1 in swon:arena positioned $(x) 140 $(z) run fill ~-1 65 ~-8 ~1 140 ~8 minecraft:air
$execute if score #event_tier swon_tmp matches 2 if score #fissure_dir swon_tmp matches 2 in swon:arena positioned $(x) 140 $(z) run fill ~-8 65 ~-1 ~8 140 ~1 minecraft:air
$execute if score #event_tier swon_tmp matches 3.. if score #fissure_dir swon_tmp matches 1 in swon:arena positioned $(x) 140 $(z) run fill ~-2 65 ~-8 ~2 140 ~8 minecraft:air
$execute if score #event_tier swon_tmp matches 3.. if score #fissure_dir swon_tmp matches 2 in swon:arena positioned $(x) 140 $(z) run fill ~-8 65 ~-2 ~8 140 ~2 minecraft:air
