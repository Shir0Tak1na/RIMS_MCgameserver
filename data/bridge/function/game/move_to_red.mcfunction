execute as @a[tag=br_blue,limit=1] run tag @s add br_red
execute as @a[tag=br_red,tag=br_blue,limit=1] run tag @s remove br_blue
