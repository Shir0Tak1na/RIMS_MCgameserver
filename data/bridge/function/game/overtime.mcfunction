execute if score #overtime br_tmp matches 1 run return 0
scoreboard players set #overtime br_tmp 1
scoreboard players set timer br_time 0
title @a subtitle {"text":"先得分的一方获胜","color":"yellow"}
title @a title {"text":"OVERTIME","color":"gold","bold":true}
bossbar set bridge:match color red
tellraw @a {"text":"[战桥] 时间到，比分相同，进入加时。","color":"gold"}
