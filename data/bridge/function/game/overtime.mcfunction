execute if score #overtime br_tmp matches 1 run return 0
scoreboard players set #overtime br_tmp 1
scoreboard players set timer br_time 0
title @a actionbar {"text":"OVERTIME","color":"gold","bold":true,"extra":[{"text":" · ","color":"dark_gray"},{"text":"先得分的一方获胜","color":"yellow"}]}
bossbar set bridge:match color red
tellraw @a {"text":"[战桥] 时间到，比分相同，进入加时。","color":"gold"}
