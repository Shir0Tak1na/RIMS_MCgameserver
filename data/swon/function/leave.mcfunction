# 取消报名：对局中不允许退赛（会破坏存活判定），等结算或房主 /function swon:stop
execute if dimension swon:arena run tellraw @s {"text":"[天弃之子] 对局中不能退赛：等结算，或让房主 /function swon:stop。","color":"red"}
execute if dimension swon:arena run return 0
tag @s remove swon_participant
tag @s remove swon_alive
tag @s remove swon_in_arena
tellraw @s {"text":"[天弃之子] 已取消报名。","color":"gray"}
