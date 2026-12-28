execute store result score #rx_material rx_roll run random value 0..1
execute if score #rx_material rx_roll matches 0 run function pubb:interference/corruption_sand_27
execute if score #rx_material rx_roll matches 1 run function pubb:interference/corruption_soil_27
scoreboard players set #rx_done rx_roll 1
