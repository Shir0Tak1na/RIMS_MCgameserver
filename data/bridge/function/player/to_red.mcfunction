gamemode adventure @s
clear @s
# 清效果 + 补满血量 / 饱食度（原来只清效果，低血量开局会带进第一回合）
function bridge:player/refresh
tag @s remove br_blue
tag @s remove br_spec
tag @s add br_alive
tag @s remove br_respawning
tag @s remove br_scored
scoreboard players set @s br_death 0
scoreboard players set @s br_y 86
scoreboard players set @s br_respawn 0
scoreboard players set @s br_arrows 0
scoreboard players set @s br_arrow 0
# 冷却交给 kit/arrow_tick 按阶梯现算：0 表示下一 tick 立即定档
execute in bridge:arena run tp @s 0.5 86 -27.5 0 0
execute in bridge:arena run spawnpoint @s 0 86 -28
