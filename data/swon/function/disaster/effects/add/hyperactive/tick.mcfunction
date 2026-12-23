execute store result score #periodic_due swon_tmp run function swon:disaster/effects/periodic_damage_gate
execute if score #periodic_due swon_tmp matches 0 run return 0
execute as @a[tag=swon_alive] if score @s swon_move matches 0 run function swon:disaster/effects/add/hyperactive/damage
