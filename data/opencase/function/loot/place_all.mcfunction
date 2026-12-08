# 对每个点位执行一次放箱子（execute as 会对每个实体各跑一遍）
execute as @e[type=armor_stand,tag=loot_point] at @s run function opencase:loot/place
# 箱子放好后点亮：玩家此时正在跳伞，能看见整张图的箱子位置
execute unless score #glow_on rims_game matches 1 run function opencase:loot/glow_all
execute unless score #glow_on rims_game matches 1 run scoreboard players set #glow_on rims_game 1
# 50 tick 后动画到位，清掉装饰实体
schedule function opencase:loot/settle 50t
# 60 tick 后再兜一次底（理论上不会触发）
schedule function opencase:loot/ensure 60t
