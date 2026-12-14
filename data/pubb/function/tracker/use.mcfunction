advancement revoke @s only pubb:player/use_tracker
scoreboard players set #tracker_found rims_game 0
execute at @s if entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated,gamemode=!spectator] run function pubb:tracker/use_aim
loot give @s loot pubb:item/tracking_pointer
execute if score #tracker_found rims_game matches 1 run function pubb:tracker/apply with storage pubb:tracker
execute if score #tracker_found rims_game matches 0 run function pubb:tracker/random
execute at @s if score #tracker_found rims_game matches 1 run title @s actionbar {"text":"","extra":[{"text":"追踪：","color":"gray"},{"selector":"@a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated,gamemode=!spectator]","color":"#7fd4ff"},{"text":"  ≈ ","color":"gray"},{"score":{"name":"#dist","objective":"rims_game"}},{"text":" 格","color":"yellow"}]}
execute if score #tracker_found rims_game matches 0 run title @s actionbar {"text":"未发现其他玩家","color":"gray"}
