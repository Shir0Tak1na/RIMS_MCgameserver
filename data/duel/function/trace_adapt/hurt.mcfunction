# @s = 受伤者（由 duel:trace/hurt 触发）
advancement revoke @s only duel:trace/hurt
execute unless score #state duel_state matches 3 run return 0
execute unless dimension duel:arena run return 0
execute unless entity @s[tag=duel_fighter] run return 0
function trace:hurt
