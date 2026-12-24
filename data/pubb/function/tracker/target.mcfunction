data modify storage pubb:tracker dim set value "pubb:arena"
execute at @s if dimension minecraft:overworld run data modify storage pubb:tracker dim set value "minecraft:overworld"
execute at @s if dimension minecraft:the_nether run data modify storage pubb:tracker dim set value "minecraft:the_nether"
execute at @s if dimension minecraft:the_end run data modify storage pubb:tracker dim set value "minecraft:the_end"
execute at @s store result storage pubb:tracker x int 1 run data get entity @a[limit=1,sort=nearest,distance=0..,tag=!rims_tracker_self,tag=!eliminated,gamemode=!spectator,gamemode=!creative] Pos[0]
execute at @s store result storage pubb:tracker y int 1 run data get entity @a[limit=1,sort=nearest,distance=0..,tag=!rims_tracker_self,tag=!eliminated,gamemode=!spectator,gamemode=!creative] Pos[1]
execute at @s store result storage pubb:tracker z int 1 run data get entity @a[limit=1,sort=nearest,distance=0..,tag=!rims_tracker_self,tag=!eliminated,gamemode=!spectator,gamemode=!creative] Pos[2]
function pubb:tracker/apply
