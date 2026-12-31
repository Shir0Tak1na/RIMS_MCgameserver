# 校验 @s 是否处于可编辑物品栏的安全状态（主世界且未在对局/观战中）
execute unless dimension minecraft:overworld run tellraw @s {"text":"[布局] 请在主世界（游戏外）自定义物品栏。","color":"red"}
execute unless dimension minecraft:overworld run return 0
execute if entity @s[tag=br_alive] run tellraw @s {"text":"[布局] 战桥对局进行中，无法编辑物品栏。","color":"red"}
execute if entity @s[tag=br_alive] run return 0
execute if entity @s[tag=br_spec] run tellraw @s {"text":"[布局] 观战中无法编辑物品栏。","color":"red"}
execute if entity @s[tag=br_spec] run return 0
execute if entity @s[tag=duel_fighter] run tellraw @s {"text":"[布局] Duel 对局进行中，无法编辑物品栏。","color":"red"}
execute if entity @s[tag=duel_fighter] run return 0
execute if entity @s[tag=duel_spec] run tellraw @s {"text":"[布局] 观战中无法编辑物品栏。","color":"red"}
execute if entity @s[tag=duel_spec] run return 0
execute if entity @s[tag=alive] run tellraw @s {"text":"[布局] 对局进行中，无法编辑物品栏。","color":"red"}
execute if entity @s[tag=alive] run return 0
execute if entity @s[tag=swon_alive] run tellraw @s {"text":"[布局] 对局进行中，无法编辑物品栏。","color":"red"}
execute if entity @s[tag=swon_alive] run return 0
execute if entity @s[tag=fbo_alive] run tellraw @s {"text":"[布局] 对局进行中，无法编辑物品栏。","color":"red"}
execute if entity @s[tag=fbo_alive] run return 0
execute if entity @s[tag=pit_in] run tellraw @s {"text":"[布局] 请先退出天坑再编辑物品栏。","color":"red"}
execute if entity @s[tag=pit_in] run return 0
execute if entity @s[tag=pit_player] run tellraw @s {"text":"[布局] 请先退出天坑再编辑物品栏。","color":"red"}
execute if entity @s[tag=pit_player] run return 0
return 1
