# 以参赛玩家为 @s：离场统一走 RIMS 的传送/重生点服务。持久档案保留，会话状态清理。
tag @s remove pit_player
tag @s remove pit_dead
scoreboard players set @s pit_deaths 0
scoreboard players set @s pit_streak 0
scoreboard players reset @s pit_rank
gamemode survival @s
clear @s
effect clear @s
title @s reset
function rims:dim/to_overworld
