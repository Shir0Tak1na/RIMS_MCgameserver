scoreboard players set #tracker_found rims_game 1
execute store result score #sx rims_game run data get entity @s Pos[0]
execute store result score #sy rims_game run data get entity @s Pos[1]
execute store result score #sz rims_game run data get entity @s Pos[2]
execute in pubb:arena run execute store result score #tx rims_game run data get entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated,gamemode=!spectator] Pos[0]
execute in pubb:arena run execute store result score #ty rims_game run data get entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated,gamemode=!spectator] Pos[1]
execute in pubb:arena run execute store result score #tz rims_game run data get entity @a[limit=1,sort=nearest,distance=0.1..,tag=!eliminated,gamemode=!spectator] Pos[2]
execute store result storage pubb:tracker x int 1 run scoreboard players get #tx rims_game
execute store result storage pubb:tracker y int 1 run scoreboard players get #ty rims_game
execute store result storage pubb:tracker z int 1 run scoreboard players get #tz rims_game
scoreboard players operation #dx rims_game = #tx rims_game
scoreboard players operation #dx rims_game -= #sx rims_game
scoreboard players operation #dy rims_game = #ty rims_game
scoreboard players operation #dy rims_game -= #sy rims_game
scoreboard players operation #dz rims_game = #tz rims_game
scoreboard players operation #dz rims_game -= #sz rims_game
scoreboard players set #neg1 rims_game -1
execute if score #dx rims_game matches ..-1 run scoreboard players operation #dx rims_game *= #neg1 rims_game
execute if score #dy rims_game matches ..-1 run scoreboard players operation #dy rims_game *= #neg1 rims_game
execute if score #dz rims_game matches ..-1 run scoreboard players operation #dz rims_game *= #neg1 rims_game
scoreboard players operation #dist rims_game = #dx rims_game
execute if score #dy rims_game > #dist rims_game run scoreboard players operation #dist rims_game = #dy rims_game
execute if score #dz rims_game > #dist rims_game run scoreboard players operation #dist rims_game = #dz rims_game
