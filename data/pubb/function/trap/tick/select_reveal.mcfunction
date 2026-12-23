$execute as @a[distance=..$(radius),gamemode=!spectator,tag=!rims_trap_owner_$(id),tag=rims_invisible,sort=nearest,limit=1] run tag @s add rims_trap_selected
