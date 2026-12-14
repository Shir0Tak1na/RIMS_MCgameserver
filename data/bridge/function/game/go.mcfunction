scoreboard players set state br_state 3
gamemode survival @a[tag=br_red]
gamemode survival @a[tag=br_blue]
execute as @a[tag=br_alive] run function bridge:kit/give

scoreboard players operation timer br_time = time_limit br_cfg
scoreboard players operation timer br_time *= #20 br_tmp
scoreboard players operation #max br_tmp = timer br_time
execute if score time_limit br_cfg matches 0 run scoreboard players set timer br_time 0
execute if score time_limit br_cfg matches 0 run scoreboard players set #max br_tmp 1
scoreboard players set #lock br_tmp 0
scoreboard players set #ui br_tmp 0
title @a actionbar {"text":"GO!","color":"green","bold":true,"extra":[{"text":" · ","color":"dark_gray"},{"text":"冲进对方基地的 3x3 洞口得分","color":"gray"}]}
function bridge:ui/update
