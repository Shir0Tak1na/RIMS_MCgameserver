execute as @a[tag=swon_alive] run scoreboard players set @s swon_move 0
execute as @a[tag=swon_alive] if score @s swon_walk > @s swon_prev_walk run scoreboard players set @s swon_move 1
execute as @a[tag=swon_alive] if score @s swon_sprint > @s swon_prev_sprint run scoreboard players set @s swon_move 1
execute as @a[tag=swon_alive] if score @s swon_swim > @s swon_prev_swim run scoreboard players set @s swon_move 1
execute as @a[tag=swon_alive] if score @s swon_fly > @s swon_prev_fly run scoreboard players set @s swon_move 1
execute as @a[tag=swon_alive] run scoreboard players operation @s swon_prev_walk = @s swon_walk
execute as @a[tag=swon_alive] run scoreboard players operation @s swon_prev_sprint = @s swon_sprint
execute as @a[tag=swon_alive] run scoreboard players operation @s swon_prev_swim = @s swon_swim
execute as @a[tag=swon_alive] run scoreboard players operation @s swon_prev_fly = @s swon_fly
