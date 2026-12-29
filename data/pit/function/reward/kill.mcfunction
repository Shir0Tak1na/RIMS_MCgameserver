# 由 pit:on_kill 成就奖励触发，@s 为击杀者；只奖励当前对局中仍在坑内的玩家。
advancement revoke @s only pit:on_kill
execute unless score #state pit_state matches 1 run return 0
execute in pit:arena positioned 0 -60 0 unless entity @s[type=minecraft:player,tag=pit_player,distance=0..100000000] run return 0
scoreboard players add @s pit_kills 1
scoreboard players add @s pit_rank 1
scoreboard players add @s pit_streak 1
scoreboard players operation @s pit_best > @s pit_streak
# 金币与经验都随当前连杀追加；经验只在未满级时发放，满级后仍可继续赚金币。
scoreboard players operation #gain pit_tmp = kill_gold pit_cfg
scoreboard players operation #gain pit_tmp += @s pit_streak
scoreboard players operation @s pit_gold += #gain pit_tmp
scoreboard players operation #gain pit_tmp = kill_xp pit_cfg
scoreboard players operation #gain pit_tmp += @s pit_streak
execute if score @s pit_level < max_level pit_cfg run scoreboard players operation @s pit_xp += #gain pit_tmp
# 每次有效击杀附带 1 个金苹果；由奖励函数直接发放到击杀者背包。
give @s minecraft:golden_apple 1
tellraw @s [{"text":"[天坑] ","color":"gold","bold":true},{"text":"击杀奖励：金币 ","color":"yellow"},{"score":{"name":"@s","objective":"pit_gold"}},{"text":" · 经验 ","color":"aqua"},{"score":{"name":"@s","objective":"pit_xp"}},{"text":" · 金苹果 ×1 ","color":"gold"},{"text":" · 连杀 ","color":"red"},{"score":{"name":"@s","objective":"pit_streak"}},{"text":"（最高 ","color":"gray"},{"score":{"name":"@s","objective":"pit_best"}},{"text":"）","color":"gray"}]
execute if score @s pit_streak matches 3 run tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"selector":"@s","color":"yellow"},{"text":" 达成 3 连杀！","color":"green"}]
execute if score @s pit_streak matches 5 run tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"selector":"@s","color":"yellow"},{"text":" 达成 5 连杀！","color":"aqua"}]
execute if score @s pit_streak matches 10 run tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"selector":"@s","color":"yellow"},{"text":" 达成 10 连杀，坑主降临！","color":"light_purple","bold":true}]
function pit:level/check
