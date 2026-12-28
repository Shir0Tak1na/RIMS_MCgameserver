# @s 玩家点击报名加入 1v1（仅主世界玩家、最多 2 人；满 2 人立即触发发车）
execute unless score #state duel_state matches 1 run return 0
execute unless dimension minecraft:overworld run tellraw @s {"text":"[Duel] 请在主世界报名。","color":"red"}
execute unless dimension minecraft:overworld run return 0
execute if entity @s[tag=duel_pending] run tellraw @s {"text":"[Duel] 你已经报名了。","color":"gray"}
execute if entity @s[tag=duel_pending] run return 0
execute store result score #pending duel_tmp run execute if entity @a[tag=duel_pending]
execute if score #pending duel_tmp matches 2.. run tellraw @s {"text":"[Duel] 本场 2 人名额已满，稍后可点击观战。","color":"red"}
execute if score #pending duel_tmp matches 2.. run return 0
tag @s add duel_pending
execute store result score #pending duel_tmp run execute if entity @a[tag=duel_pending]
tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"selector":"@s","color":"yellow"},{"text":" 已报名（","color":"green"},{"score":{"name":"#pending","objective":"duel_tmp"},"color":"gold"},{"text":"/2）。","color":"green"}]
# 凑齐 2 人后立即将 plan_timer 拨到 1，下一 tick 由 rims:plan/tick 立刻触发入场开打
execute if score #pending duel_tmp matches 2 if score plan_game rims_plan matches 7 if score plan_phase rims_plan matches 3 run scoreboard players set plan_timer rims_plan 1
