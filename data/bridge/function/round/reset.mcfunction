execute unless score state br_state matches 4 run return 0
execute as @a[tag=br_red] run tp @s -851.5 85 -290.5 0 0
execute as @a[tag=br_blue] run tp @s -851.5 85 -218.5 180 0
execute if score restore_goal br_cfg matches 1 run function bridge:arena/restore
execute as @a[tag=br_alive] run function bridge:kit/give
tag @a remove br_scored
scoreboard players set #lock br_tmp 0
scoreboard players set #ui br_tmp 0
scoreboard players set state br_state 3
title @a subtitle {"text":"比分 ","color":"gray"}
title @a title {"text":"READY","color":"green","bold":true}
function bridge:ui/update
