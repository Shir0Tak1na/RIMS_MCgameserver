# 时不我待：任意物品栏格生效的一次性免死。由 pubb:death/tick 在尸体箱之前调用。
# 没有这件物品就正常返回，让尸体箱照常处理。
execute store result score #nt_n rims_game run clear @s minecraft:totem_of_undying[minecraft:custom_data~{rims_not_today:true}] 0
execute if score #nt_n rims_game matches ..0 run return 0
# 消耗 1 个，撤销这次死亡计数，并跳过尸体箱
clear @s minecraft:totem_of_undying[minecraft:custom_data~{rims_not_today:true}] 1
scoreboard players remove @s rims_death 1
scoreboard players operation @s rims_death_last = @s rims_death
# 1 点血 + 原版图腾效果
data modify entity @s Health set value 1.0f
effect give @s minecraft:regeneration 45 1 true
effect give @s minecraft:absorption 5 1 true
effect give @s minecraft:fire_resistance 40 0 true
execute in pubb:arena run playsound minecraft:item.totem.use player @s ~ ~ ~ 1 1
execute in pubb:arena run particle minecraft:totem_of_undying ~ ~1 ~ 0.5 1 0.5 0.1 30 normal
title @s actionbar {"text":"时不我待：你活下来了。","color":"#7fae5a"}
