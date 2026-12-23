execute if score state br_state matches 5 run return 0
function rims:music/stop
scoreboard players set state br_state 5
scoreboard players set #lock br_tmp 1
title @a actionbar {"text":"DRAW","color":"gray","bold":true,"extra":[{"text":" · ","color":"dark_gray"},{"text":"双方都没有留下胜者","color":"gray"}]}
bossbar set bridge:match visible false
scoreboard players set #over br_tmp 100
tellraw @a {"text":"[战桥] 平局。","color":"gray"}
