advancement revoke @s only rims:infinite/boat
execute unless entity @s[gamemode=creative] run scoreboard players set @s inf_last 22
# 眼睛高度往前 2 格，向下半格左右，落在脚部高度
execute at @s anchored eyes positioned ^ ^ ^2 run summon minecraft:oak_boat ~ ~-0.2 ~
