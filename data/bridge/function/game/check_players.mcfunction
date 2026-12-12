# 每 tick：队伍人数统计 → 断线宽限 → 判负
# 一队归零后先计时 dc_grace（默认 200t = 10 秒），期间有人回来就清零，避免网络抖动直接判负
execute if score #solo br_tmp matches 1 run return 0
scoreboard players set #r br_tmp 0
scoreboard players set #b br_tmp 0
execute as @a[tag=br_red] run scoreboard players add #r br_tmp 1
execute as @a[tag=br_blue] run scoreboard players add #b br_tmp 1

execute if score #r br_tmp matches 1.. run scoreboard players set #r0 br_tmp 0
execute if score #b br_tmp matches 1.. run scoreboard players set #b0 br_tmp 0
execute if score #r br_tmp matches 0 run scoreboard players add #r0 br_tmp 1
execute if score #b br_tmp matches 0 run scoreboard players add #b0 br_tmp 1

execute if score #r br_tmp matches 0 if score #b br_tmp matches 1.. if score #r0 br_tmp >= dc_grace br_cfg run function bridge:game/win_blue
execute if score #b br_tmp matches 0 if score #r br_tmp matches 1.. if score #b0 br_tmp >= dc_grace br_cfg run function bridge:game/win_red
execute if score #r br_tmp matches 0 if score #b br_tmp matches 0 if score #r0 br_tmp >= dc_grace br_cfg if score #b0 br_tmp >= dc_grace br_cfg run function bridge:game/draw
