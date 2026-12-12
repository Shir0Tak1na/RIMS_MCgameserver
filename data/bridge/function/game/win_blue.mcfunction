execute if score state br_state matches 5 run return 0
scoreboard players set state br_state 5
scoreboard players set #lock br_tmp 1
title @a subtitle {"text":"蓝队率先攻破红队洞口","color":"gray"}
title @a title {"text":"蓝队胜利","color":"blue","bold":true}
execute as @a[tag=br_blue] run title @s subtitle {"text":"你们赢下了这场战桥","color":"yellow"}
execute as @a[tag=br_blue] run title @s title {"text":"VICTORY","color":"gold","bold":true}
execute as @a[tag=br_red] run title @s subtitle {"text":"蓝队率先达到目标分","color":"gray"}
execute as @a[tag=br_red] run title @s title {"text":"GAME OVER","color":"red","bold":true}
execute at @a[tag=br_blue] run particle minecraft:firework ~ ~1 ~ 0.5 0.5 0.5 0.2 50
playsound minecraft:entity.player.levelup master @a -852 85 -255 1 1
bossbar set bridge:match visible false
scoreboard players set #over br_tmp 100
tellraw @a {"text":"[战桥] 蓝队获胜！","color":"blue","bold":true}
