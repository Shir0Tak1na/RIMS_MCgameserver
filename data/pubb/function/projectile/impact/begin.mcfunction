tag @s remove rims_proj_flying
scoreboard players operation #rx_cur_pid rx_roll = @s rx_pid
function pubb:projectile/impact/fx
execute if score @s rx_type matches 1 run function pubb:projectile/impact/emt
execute if score @s rx_type matches 2 run function pubb:projectile/impact/blast
execute if score @s rx_type matches 3 run function pubb:projectile/impact/purge
execute if score @s rx_type matches 4 unless entity @s[tag=rims_proj_direct] run function pubb:projectile/impact/cobweb
execute if score @s rx_type matches 5 run function pubb:projectile/impact/knockback
execute if score @s rx_type matches 6 run function pubb:projectile/impact/pearl
execute if score @s rx_type matches 7 run function pubb:projectile/impact/cluster
function pubb:projectile/finish_expire
