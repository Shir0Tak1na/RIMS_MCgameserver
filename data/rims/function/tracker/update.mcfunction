execute store result score #tracker_n rims_game run clear @s minecraft:recovery_compass[minecraft:custom_data~{rims_tracker:true}] 0
execute if score #tracker_n rims_game matches 1.. run function rims:tracker/set
