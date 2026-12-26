# /function swon:leave：退出统一报名候场（只退天弃之子）；对局中不允许退赛（会破坏存活判定），等结算或房主 stop。
function swon:signup/limits
scoreboard players set #left swon_tmp 0
execute if entity @s[tag=rims_signup_pending,scores={rims_signup_game=4}] run scoreboard players set #left swon_tmp 1
execute if score #left swon_tmp matches 1 run function rims:signup/leave_game
execute if score #left swon_tmp matches 1 run return 0
execute if dimension swon:arena run tellraw @s {"text":"[天弃之子] 对局中不能退赛：等结算，或让房主 /function swon:stop。","color":"red"}
execute if dimension swon:arena run return 0
# 对局外清理可能残留的参赛身份（正常结算/离场已清）；通用报名名单不受影响。
tag @s remove swon_participant
tag @s remove swon_alive
tag @s remove swon_in_arena
tellraw @s {"text":"[天弃之子] 你没有天弃之子的报名记录（如已离开参赛名单则已清理）。","color":"gray"}
