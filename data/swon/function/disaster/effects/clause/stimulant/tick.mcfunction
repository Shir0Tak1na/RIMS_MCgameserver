execute as @a[tag=swon_alive,tag=!swon_stimulant_upgrade] unless score @s swon_hurt matches 1.. run effect give @s minecraft:speed 2 1 true
execute as @a[tag=swon_alive,tag=swon_stimulant_upgrade] unless score @s swon_hurt matches 1.. run effect give @s minecraft:speed 2 2 true
execute as @a[tag=swon_alive] if score @s swon_hurt matches 1.. run effect clear @s minecraft:speed
execute as @a[tag=swon_alive] if score @s swon_hurt matches 1.. run effect give @s minecraft:slowness 2 1 true
