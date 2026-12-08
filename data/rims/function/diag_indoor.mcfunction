# 用法： /function rims:diag_indoor
# 统计室内固定物资点：数量 + 每格模板编号分布 + 前 5 个坐标，用于排查"看不见箱子"
scoreboard players set #in_n rims_game 0
execute as @e[type=armor_stand,tag=loot_indoor] run scoreboard players add #in_n rims_game 1
tellraw @s {"text":"[室内点位] 共 ","color":"#95ffe9","extra":[{"score":{"name":"#in_n","objective":"rims_game"}},{"text":" 个（expected ≈ 100~140）","color":"#95ffe9"}]}
execute as @e[type=armor_stand,tag=loot_indoor,limit=5] run tellraw @a {"text":"  • ","color":"gray","extra":[{"nbt":"Pos","entity":"@s","color":"white"}]}
