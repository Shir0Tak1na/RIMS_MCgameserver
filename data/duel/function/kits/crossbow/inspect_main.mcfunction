# 检查主手已装填的投射物；空弩/未装填状态直接返回，不覆盖此前记录的弹种。
execute unless data entity @s SelectedItem.components."minecraft:charged_projectiles"[0] run return 0
scoreboard players set @s duel_bolt 0
execute if data entity @s SelectedItem.components."minecraft:charged_projectiles"[{id:"minecraft:tipped_arrow",components:{"minecraft:potion_contents":{potion:"minecraft:harming"}}}] run scoreboard players set @s duel_bolt 1
execute if data entity @s SelectedItem.components."minecraft:charged_projectiles"[{id:"minecraft:tipped_arrow",components:{"minecraft:potion_contents":{potion:"minecraft:strong_harming"}}}] run scoreboard players set @s duel_bolt 2
execute if data entity @s SelectedItem.components."minecraft:charged_projectiles"[{id:"minecraft:spectral_arrow"}] run scoreboard players set @s duel_bolt 3
