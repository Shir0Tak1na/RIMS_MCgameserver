execute unless score state br_state matches 4 run return 0
execute as @a[tag=br_red] run execute in bridge:arena run tp @s 0.5 86 -27.5 0 0
execute as @a[tag=br_blue] run execute in bridge:arena run tp @s 0.5 86 28.5 180 0
execute if score restore_goal br_cfg matches 1 run function bridge:arena/restore
# 复位时把血量 / 饱食度一起拉满（旧版只重发 kit，不回血不回饥饿）
execute as @a[tag=br_alive] run function bridge:player/refresh
execute as @a[tag=br_alive] run function bridge:kit/give
tag @a remove br_scored
scoreboard players set #lock br_tmp 0
scoreboard players set #ui br_tmp 0
scoreboard players set state br_state 3
title @a actionbar {"text":"READY","color":"green","bold":true,"extra":[{"text":" · ","color":"dark_gray"},{"text":"红 ","color":"red","extra":[{"score":{"name":"红队","objective":"br_score"}},{"text":"  :  ","color":"gray"},{"score":{"name":"蓝队","objective":"br_score"}},{"text":"  蓝","color":"blue"}]}]}
function bridge:ui/update
