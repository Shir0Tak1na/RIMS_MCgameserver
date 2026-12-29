# Duel 专用：主手弹匣连发时补回一发与当前 @s duel_bolt 同弹种的实弹（药箭/光灵箭不降级成普通箭）。
execute if score @s duel_bolt matches 3 run loot replace entity @s weapon.mainhand loot pubb:item/repeater_crossbow/loaded_spectral
execute unless score @s duel_bolt matches 3 run loot replace entity @s weapon.mainhand loot pubb:item/repeater_crossbow/loaded
execute if score @s duel_bolt matches 1 run item modify entity @s weapon.mainhand {"type":"minecraft:set_components","components":{"minecraft:charged_projectiles":[{"id":"minecraft:tipped_arrow","count":1,"components":{"minecraft:potion_contents":{"potion":"minecraft:harming"}}}]}}
execute if score @s duel_bolt matches 2 run item modify entity @s weapon.mainhand {"type":"minecraft:set_components","components":{"minecraft:charged_projectiles":[{"id":"minecraft:tipped_arrow","count":1,"components":{"minecraft:potion_contents":{"potion":"minecraft:strong_harming"}}}]}}
