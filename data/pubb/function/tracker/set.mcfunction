tag @s add rims_tracker_self
execute at @s if entity @a[limit=1,sort=nearest,distance=0..,tag=!rims_tracker_self,tag=!eliminated,gamemode=!spectator,gamemode=!creative] run function pubb:tracker/target
execute at @s unless entity @a[limit=1,sort=nearest,distance=0..,tag=!rims_tracker_self,tag=!eliminated,gamemode=!spectator,gamemode=!creative] run function pubb:tracker/random
tag @s remove rims_tracker_self
