execute unless score state br_state matches 3 run return 0
execute unless score #lock br_tmp matches 0 run return 0
scoreboard players set #lock br_tmp 1
scoreboard players add 蓝队 br_score 1
title @a actionbar {"text":"蓝队 +1","color":"blue","bold":true,"extra":[{"text":" · ","color":"dark_gray"},{"text":"蓝队攻破了红队的洞口","color":"gray"}]}
execute as @a[tag=br_red] run title @s actionbar {"text":"失守","color":"red","bold":true,"extra":[{"text":" · ","color":"dark_gray"},{"text":"红队洞口失守","color":"gray"}]}
execute at @a[tag=br_blue] run particle minecraft:firework ~ ~1 ~ 0.4 0.4 0.4 0.15 30
execute in bridge:arena run playsound minecraft:entity.player.levelup master @a 0 85 0 4 1
tellraw @a {"text":"[战桥] 蓝队得分，当前比分 ","color":"blue","extra":[{"score":{"name":"红队","objective":"br_score"}},{"text":" : ","color":"gray"},{"score":{"name":"蓝队","objective":"br_score"}}]}
execute if score target_goals br_cfg matches 1.. if score 蓝队 br_score >= target_goals br_cfg run function bridge:game/win_blue
execute if score target_goals br_cfg matches 1.. if score 蓝队 br_score >= target_goals br_cfg run return 0
execute if score #overtime br_tmp matches 1 run function bridge:game/win_blue
execute if score #overtime br_tmp matches 1 run return 0
scoreboard players set #reset br_tmp 40
scoreboard players set state br_state 4
function bridge:ui/update
