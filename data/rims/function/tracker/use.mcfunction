advancement revoke @s only rims:player/use_tracker
scoreboard players set #tracker_found rims_game 0
execute at @s if entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated,gamemode=!spectator] run function rims:tracker/use_aim
loot give @s loot rims:item/tracking_pointer
execute if score #tracker_found rims_game matches 1 run function rims:tracker/apply with storage rims:tracker
execute if score #tracker_found rims_game matches 0 run function rims:tracker/random
execute at @s if score #tracker_found rims_game matches 1 run title @s actionbar {"text":"","extra":[{"text":"追踪：","color":"gray"},{"selector":"@a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated,gamemode=!spectator]","color":"#7fd4ff"},{"text":"  ≈ ","color":"gray"},{"score":{"name":"#dist","objective":"rims_game"}},{"text":" 格","color":"yellow"}]}
execute if score #tracker_found rims_game matches 0 run title @s actionbar {"text":"未发现其他玩家","color":"gray"}
