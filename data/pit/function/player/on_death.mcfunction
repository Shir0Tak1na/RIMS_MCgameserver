# 以刚死亡且 pit_deaths>=1 的 pit_player 为 @s。先归零死亡计数，避免每 tick 重复触发。
scoreboard players set @s pit_deaths 0
scoreboard players set @s pit_streak 0
scoreboard players add @s pit_death_total 1
# pit_health 是原版只读的 health 准则，不能手动清零；用 pit_dead 标记本次死亡，由 respawn 负责清除。
tag @s add pit_dead
tellraw @a [{"text":"[天坑] ","color":"gold","bold":true},{"selector":"@s","color":"red"},{"text":" 被击败，连杀清零。","color":"red"}]
title @s title {"text":"你被击败了","color":"red","bold":true}
title @s subtitle {"text":"正在返回战场……","color":"gray"}
