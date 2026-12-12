execute as @a[tag=br_red,limit=1] run tag @s add br_blue
execute as @a[tag=br_red,tag=br_blue,limit=1] run tag @s remove br_red
