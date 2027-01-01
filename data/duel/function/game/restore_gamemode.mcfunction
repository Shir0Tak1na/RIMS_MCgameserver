# 按入场前记录的原模式恢复玩家 @s 的游戏模式；旧存档没有记录时按生存处理。
execute if score @s duel_gm matches 1 run gamemode creative @s
execute if score @s duel_gm matches 2 run gamemode adventure @s
execute if score @s duel_gm matches 3 run gamemode spectator @s
execute unless score @s duel_gm matches 1..3 run gamemode survival @s
