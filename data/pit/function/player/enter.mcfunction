# 以主世界玩家为 @s；由 pit:join（或别名 pit:start）在会话运行后调用。已参赛者重复调用不会清空装备或重置连杀。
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
# pit_health 由只读的 health 准则自动同步，不需要也不能手动写入。
tag @s add pit_player
tag @s remove pit_dead
scoreboard players operation @s pit_sid = #sid pit_tmp
# 迁移兼容：清理旧版天坑报名残留（game=6）的通用候场标记；新流程不再产生天坑报名。
execute if entity @s[tag=rims_signup_pending,scores={rims_signup_game=6}] run function rims:signup/consume
gamemode adventure @s
clear @s
effect clear @s
title @s reset
# 落点、随机分散与出生点统一交给活动地图的 spawn 钩子（已在 pit:arena 内调用）。
execute in pit:arena run function #pit:map/spawn
function pit:player/equip
function pit:player/effects
function pit:player/hud
title @s title {"text":"天坑","color":"gold","bold":true}
title @s subtitle {"text":"击杀对手，赚取金币，冲击转生！","color":"gray"}
tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"selector":"@s","color":"yellow"},{"text":" 加入了战斗！点击 ","color":"yellow"},{"text":"[商店]","color":"green","bold":true,"click_event":{"action":"run_command","command":"/function pit:shop"},"hover_event":{"action":"show_text","value":"/function pit:shop — 用金币购买补给"}}]
tellraw @s [{"text":"[天坑] 随时可点 ","color":"gray"},{"text":"[一键退出]","color":"red","bold":true,"click_event":{"action":"run_command","command":"/function pit:leave"},"hover_event":{"action":"show_text","value":"/function pit:leave — 立即离场（保留战绩）；最后一人退出自动结束对局"}}]
