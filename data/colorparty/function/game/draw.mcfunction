execute if score state cp_state matches 6 run return 0
scoreboard players set state cp_state 6
title @a subtitle {"text":"所有玩家都掉下去了","color":"gray"}
title @a title {"text":"DRAW","color":"gray","bold":true}
bossbar set colorparty:round visible false
scoreboard players set #over cp_tmp 100
tellraw @a {"text":"[色盲派对] 本局平局。","color":"gray"}
