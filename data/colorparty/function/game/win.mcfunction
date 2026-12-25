execute if score state cp_state matches 6 run return 0
scoreboard players set state cp_state 6
title @a subtitle {"text":"你是最后的幸存者","color":"yellow"}
title @a title {"text":"VICTORY","color":"gold","bold":true}
execute as @a[tag=cp_alive] run title @s subtitle {"text":"撑到了最后","color":"yellow"}
execute as @a[tag=cp_alive] run title @s title {"text":"WINNER","color":"gold","bold":true}
execute in colorparty:arena run execute at @a[tag=cp_alive] run particle minecraft:firework ~ ~1 ~ 0.5 0.5 0.5 0.2 50
execute in colorparty:arena run playsound minecraft:entity.player.levelup master @a[distance=0..] 0 201 0 1 1
bossbar set colorparty:round visible false
scoreboard players set #over cp_tmp 100
tellraw @a {"text":"[色盲派对] 本局结束，胜者已产生。","color":"gold"}
