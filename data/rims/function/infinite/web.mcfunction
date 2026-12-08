# 无限蜘蛛网：放下后只记录，返还延到下一 tick（同 tick 内改背包会和放置消耗抢同步，客户端会显示为空）
advancement revoke @s only rims:infinite/web
execute unless entity @s[gamemode=creative] run scoreboard players set @s inf_last 8
