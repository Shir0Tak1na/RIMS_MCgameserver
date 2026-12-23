execute if score state br_state matches 5 run return 0
function rims:music/stop
scoreboard players set state br_state 5
scoreboard players set #lock br_tmp 1
title @a actionbar {"text":"蓝队胜利","color":"blue","bold":true,"extra":[{"text":" · ","color":"dark_gray"},{"text":"蓝队率先攻破红队洞口","color":"gray"}]}
execute as @a[tag=br_blue] run title @s actionbar {"text":"VICTORY","color":"gold","bold":true,"extra":[{"text":" · ","color":"dark_gray"},{"text":"你们赢下了这场战桥","color":"yellow"}]}
execute as @a[tag=br_red] run title @s actionbar {"text":"GAME OVER","color":"red","bold":true,"extra":[{"text":" · ","color":"dark_gray"},{"text":"蓝队率先达到目标分","color":"gray"}]}
execute at @a[tag=br_blue] run particle minecraft:firework ~ ~1 ~ 0.5 0.5 0.5 0.2 50
execute in bridge:arena run playsound minecraft:entity.player.levelup master @a 0 85 0 4 1
bossbar set bridge:match visible false
scoreboard players set #over br_tmp 100
tellraw @a {"text":"[战桥] 蓝队获胜！","color":"blue","bold":true}
