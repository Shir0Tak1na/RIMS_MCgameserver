execute if score #solo br_tmp matches 1 run return 0
scoreboard players set #r br_tmp 0
scoreboard players set #b br_tmp 0
execute as @a[tag=br_red] run scoreboard players add #r br_tmp 1
execute as @a[tag=br_blue] run scoreboard players add #b br_tmp 1
execute if score #r br_tmp matches 0 if score #b br_tmp matches 1.. run function bridge:game/win_blue
execute if score #b br_tmp matches 0 if score #r br_tmp matches 1.. run function bridge:game/win_red
execute if score #r br_tmp matches 0 if score #b br_tmp matches 0 run function bridge:game/draw
