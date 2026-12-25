# @s = 攻击者（由 duel:trace/attack 触发）
advancement revoke @s only duel:trace/attack
execute unless score #state duel_state matches 3 run return 0
execute unless dimension duel:arena run return 0
execute unless entity @s[tag=duel_fighter] run return 0
execute if entity @s[tag=duel_p1] as @a[tag=duel_p2] run scoreboard players set @s trace_att 1
execute if entity @s[tag=duel_p1] as @a[tag=duel_p2] run scoreboard players set @s trace_win 2
execute if entity @s[tag=duel_p2] as @a[tag=duel_p1] run scoreboard players set @s trace_att 2
execute if entity @s[tag=duel_p2] as @a[tag=duel_p1] run scoreboard players set @s trace_win 2
function trace:attack
