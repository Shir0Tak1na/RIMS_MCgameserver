# 自动归队（手动执行 /function bridge:join/auto 用）：补进「人数较少的那队」，人数相同优先红队
# 与开局分队（game/split → split_one）用同一套判定；#r / #b 实时重算，所以连点也总能补到人少的一边
function bridge:join/check_select
execute unless score #pick_ok br_tmp matches 1 run return 0
scoreboard players set #r br_tmp 0
scoreboard players set #b br_tmp 0
execute as @a[tag=br_red] run scoreboard players add #r br_tmp 1
execute as @a[tag=br_blue] run scoreboard players add #b br_tmp 1
execute if score #r br_tmp <= #b br_tmp run function bridge:game/assign_red
execute if score #r br_tmp > #b br_tmp run function bridge:game/assign_blue
execute if entity @s[tag=br_red] run tellraw @s {"text":"[战桥] 已自动归队：红队。","color":"red"}
execute if entity @s[tag=br_blue] run tellraw @s {"text":"[战桥] 已自动归队：蓝队。","color":"blue"}
