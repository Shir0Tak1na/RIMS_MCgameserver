# 以玩家为 @s。经验足够就循环升级；每次递归都从剩余经验重新判断，满级后停止。
execute unless score @s pit_level < max_level pit_cfg run return 0
scoreboard players operation #need pit_tmp = @s pit_level
scoreboard players operation #need pit_tmp *= xp_per_level pit_cfg
execute if score @s pit_xp < #need pit_tmp run return 0
scoreboard players operation @s pit_xp -= #need pit_tmp
scoreboard players add @s pit_level 1
execute unless score @s pit_gold matches 0.. run scoreboard players set @s pit_gold 0
scoreboard players operation @s pit_gold += level_reward pit_cfg
tellraw @s [{"text":"[天坑] ","color":"gold","bold":true},{"text":"升级！当前等级 ","color":"green"},{"score":{"name":"@s","objective":"pit_level"}},{"text":"，奖励金币 ","color":"yellow"},{"score":{"name":"@s","objective":"pit_gold"}}]
execute if score @s pit_level = max_level pit_cfg run tellraw @s [{"text":"[天坑] 已达最高等级！输入 ","color":"gold"},{"text":"/function pit:prestige","color":"light_purple","bold":true,"click_event":{"action":"run_command","command":"/function pit:prestige"},"hover_event":{"action":"show_text","value":"转生：等级回到 1，永久提高生命祝福"}}]
execute if score @s pit_level < max_level pit_cfg run function pit:level/check
