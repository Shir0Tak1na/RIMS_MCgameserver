# 玩家入口：加入色盲派对报名/候场；对局开始后不再接受报名
execute unless entity @s[type=minecraft:player] run return 0
execute if score state cp_state matches 3..6 run tellraw @s {"text":"[色盲派对] 对局进行中，请等本局结束后再加入。","color":"red"}
execute if score state cp_state matches 3..6 run return 0
execute unless entity @s[gamemode=survival] unless entity @s[gamemode=adventure] run tellraw @s {"text":"[色盲派对] 只有生存/冒险模式可以报名；创造/旁观算观众。","color":"red"}
execute unless entity @s[gamemode=survival] unless entity @s[gamemode=adventure] run return 0
function colorparty:signup/limits
function rims:signup/prune_ineligible
function rims:signup/join_player
