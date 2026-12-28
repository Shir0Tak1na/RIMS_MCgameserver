# @s 玩家退出报名
execute unless score #state duel_state matches 1 run return 0
execute unless entity @s[tag=duel_pending] run tellraw @s {"text":"[Duel] 你当前不在报名名单里。","color":"gray"}
execute unless entity @s[tag=duel_pending] run return 0
tag @s remove duel_pending
execute store result score #pending duel_tmp run execute if entity @a[tag=duel_pending]
tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"selector":"@s","color":"yellow"},{"text":" 已退出报名（","color":"yellow"},{"score":{"name":"#pending","objective":"duel_tmp"},"color":"gold"},{"text":"/2）。","color":"yellow"}]
