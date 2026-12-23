scoreboard players add @s rx_age 1
execute if score @s rx_age > @s rx_life run function pubb:projectile/finish_expire
execute if entity @s[tag=rims_proj_flying] run function pubb:projectile/tick/trail
execute if entity @s[tag=rims_proj_flying] run function pubb:projectile/tick/advance
