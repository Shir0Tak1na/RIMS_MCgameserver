# Kit 3：BuildUHC 结束清理：恢复对局前的 natural_health_regeneration 规则
execute unless score #regen_saved duel_tmp matches 1 run return 0
execute if score #old_regen duel_tmp matches 1 run gamerule natural_health_regeneration true
execute if score #old_regen duel_tmp matches 0 run gamerule natural_health_regeneration false
scoreboard players set #regen_saved duel_tmp 0
