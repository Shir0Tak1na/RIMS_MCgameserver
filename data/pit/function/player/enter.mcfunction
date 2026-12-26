# 以主世界玩家为 @s；由 pit:start 的运行分支或 pit:plan/enter 调用。已参赛者重复调用不会清空装备或重置连杀。
execute unless score #state pit_state matches 1 run return 0
execute unless entity @s[type=minecraft:player] run return 0
execute if entity @s[tag=pit_player] run return 0
# 持久档案：只补零/非法值，金币、经验、击杀、死亡总数、最高连杀和转生跨局保留。
scoreboard players add @s pit_gold 0
scoreboard players add @s pit_xp 0
scoreboard players add @s pit_kills 0
scoreboard players add @s pit_death_total 0
scoreboard players add @s pit_best 0
execute unless score @s pit_level matches 1.. run scoreboard players set @s pit_level 1
execute unless score @s pit_prestige matches 0.. run scoreboard players set @s pit_prestige 0
execute unless score @s pit_gold matches 0.. run scoreboard players set @s pit_gold 0
execute unless score @s pit_xp matches 0.. run scoreboard players set @s pit_xp 0
execute unless score @s pit_death_total matches 0.. run scoreboard players set @s pit_death_total 0
execute unless score @s pit_best matches 0.. run scoreboard players set @s pit_best 0
# 会话状态：死亡计数清零，连杀从 0 开始；击杀榜初始等于个人累计击杀。
scoreboard players set @s pit_deaths 0
scoreboard players set @s pit_streak 0
scoreboard players operation @s pit_rank = @s pit_kills
scoreboard players add @s pit_health 0
tag @s add pit_player
tag @s remove pit_dead
# 报名成功的玩家在入场时消费通用候场标记（直接加入者也清掉可能残留的候场身份）
execute if entity @s[tag=rims_signup_pending,scores={rims_signup_game=6}] run function rims:signup/consume
gamemode adventure @s
clear @s
effect clear @s
title @s reset
execute in pit:arena run tp @s 0 -9 0
execute in pit:arena run spreadplayers 0 0 4 18 false @s
# spawnpoint 的维度跟随命令源，必须显式在 pit:arena 执行。
execute in pit:arena run spawnpoint @s 0 -9 0
function pit:player/equip
function pit:player/effects
function pit:player/hud
title @s title {"text":"天坑","color":"gold","bold":true}
title @s subtitle {"text":"击杀对手，赚取金币，冲击转生！","color":"gray"}
tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"selector":"@s","color":"yellow"},{"text":" 加入了战斗！点击 ","color":"yellow"},{"text":"[商店]","color":"green","bold":true,"click_event":{"action":"run_command","command":"/function pit:shop"},"hover_event":{"action":"show_text","value":"/function pit:shop — 用金币购买补给"}}]
