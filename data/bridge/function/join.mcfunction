# 玩家入口：加入战桥报名/候场（与 join/red、join/blue 的队标预选是两回事）
execute unless entity @s[type=minecraft:player] run return 0
execute if score state br_state matches 3..5 run tellraw @s {"text":"[战桥] 对局进行中，请等本局结束后再加入。","color":"red"}
execute if score state br_state matches 3..5 run return 0
execute unless entity @s[gamemode=survival] unless entity @s[gamemode=adventure] run tellraw @s {"text":"[战桥] 只有生存/冒险模式可以报名；创造/旁观算观众。","color":"red"}
execute unless entity @s[gamemode=survival] unless entity @s[gamemode=adventure] run return 0
function bridge:signup/limits
function rims:signup/prune_ineligible
function rims:signup/join_player
