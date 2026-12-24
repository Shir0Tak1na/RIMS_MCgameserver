scoreboard players set #tracker_found rims_game 1
execute store result score #sx rims_game run data get entity @s Pos[0]
execute store result score #sy rims_game run data get entity @s Pos[1]
execute store result score #sz rims_game run data get entity @s Pos[2]
execute at @s store result score @s tracker_tx run data get entity @a[limit=1,sort=nearest,distance=0..,tag=!rims_tracker_self,tag=!eliminated,gamemode=!spectator,gamemode=!creative] Pos[0]
execute at @s store result score @s tracker_ty run data get entity @a[limit=1,sort=nearest,distance=0..,tag=!rims_tracker_self,tag=!eliminated,gamemode=!spectator,gamemode=!creative] Pos[1]
execute at @s store result score @s tracker_tz run data get entity @a[limit=1,sort=nearest,distance=0..,tag=!rims_tracker_self,tag=!eliminated,gamemode=!spectator,gamemode=!creative] Pos[2]
scoreboard players operation #dx rims_game = @s tracker_tx
scoreboard players operation #dx rims_game -= #sx rims_game
scoreboard players operation #dy rims_game = @s tracker_ty
scoreboard players operation #dy rims_game -= #sy rims_game
scoreboard players operation #dz rims_game = @s tracker_tz
scoreboard players operation #dz rims_game -= #sz rims_game
scoreboard players set #neg1 rims_game -1
execute if score #dx rims_game matches ..-1 run scoreboard players operation #dx rims_game *= #neg1 rims_game
execute if score #dy rims_game matches ..-1 run scoreboard players operation #dy rims_game *= #neg1 rims_game
execute if score #dz rims_game matches ..-1 run scoreboard players operation #dz rims_game *= #neg1 rims_game
scoreboard players operation #dist rims_game = #dx rims_game
execute if score #dy rims_game > #dist rims_game run scoreboard players operation #dist rims_game = #dy rims_game
execute if score #dz rims_game > #dist rims_game run scoreboard players operation #dist rims_game = #dz rims_game
