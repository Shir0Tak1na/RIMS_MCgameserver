# 25x25 范围内随机取点，TNT / 恶魂火球各 50% 混合投放
execute store result score #bx2 safe_zone run random value -12..12
execute store result score #bz2 safe_zone run random value -12..12
scoreboard players operation #bx safe_zone = #bomb_x safe_zone
scoreboard players operation #bx safe_zone += #bx2 safe_zone
scoreboard players operation #bz safe_zone = #bomb_z safe_zone
scoreboard players operation #bz safe_zone += #bz2 safe_zone
execute store result storage rims:bomb x int 1 run scoreboard players get #bx safe_zone
execute store result storage rims:bomb z int 1 run scoreboard players get #bz safe_zone

execute store result score #bomb_kind safe_zone run random value 1..2
execute if score #bomb_kind safe_zone matches 1 run function rims:bomb_summon_tnt with storage rims:bomb
execute if score #bomb_kind safe_zone matches 2 run function rims:bomb_summon_fireball with storage rims:bomb

# 0.375 秒：7/8 tick 交替，平均 7.5t
execute unless score #bomb_alt safe_zone matches 0..1 run scoreboard players set #bomb_alt safe_zone 0
scoreboard players operation #bomb_tmp safe_zone = #bomb_alt safe_zone
execute if score #bomb_tmp safe_zone matches 0 run scoreboard players set #bomb_dcd safe_zone 7
execute if score #bomb_tmp safe_zone matches 1 run scoreboard players set #bomb_dcd safe_zone 8
execute if score #bomb_tmp safe_zone matches 0 run scoreboard players set #bomb_alt safe_zone 1
execute if score #bomb_tmp safe_zone matches 1 run scoreboard players set #bomb_alt safe_zone 0
