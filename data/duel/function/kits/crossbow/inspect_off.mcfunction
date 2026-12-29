# 检查副手已装填的投射物（副手槽位 -106b）；写入独立的 @s duel_bolt_off，空弩/未装填直接返回不覆盖。
execute unless data entity @s Inventory[{Slot:-106b}].components."minecraft:charged_projectiles"[0] run return 0
scoreboard players set @s duel_bolt_off 0
execute if data entity @s Inventory[{Slot:-106b}].components."minecraft:charged_projectiles"[{id:"minecraft:tipped_arrow",components:{"minecraft:potion_contents":{potion:"minecraft:harming"}}}] run scoreboard players set @s duel_bolt_off 1
execute if data entity @s Inventory[{Slot:-106b}].components."minecraft:charged_projectiles"[{id:"minecraft:tipped_arrow",components:{"minecraft:potion_contents":{potion:"minecraft:strong_harming"}}}] run scoreboard players set @s duel_bolt_off 2
execute if data entity @s Inventory[{Slot:-106b}].components."minecraft:charged_projectiles"[{id:"minecraft:spectral_arrow"}] run scoreboard players set @s duel_bolt_off 3
