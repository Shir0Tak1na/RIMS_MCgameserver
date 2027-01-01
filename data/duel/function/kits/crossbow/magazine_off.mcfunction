# Duel 专用：副手弹匣连发时按副手独立跟踪值 @s duel_bolt_off 补回同弹种实弹（药箭/光灵箭不降级成普通箭）。
execute if score @s duel_bolt_off matches 3 run loot replace entity @s weapon.offhand loot pubb:item/repeater_crossbow/loaded_spectral
execute unless score @s duel_bolt_off matches 3 run loot replace entity @s weapon.offhand loot pubb:item/repeater_crossbow/loaded
execute if score @s duel_bolt_off matches 1 run item modify entity @s weapon.offhand {"type":"minecraft:set_components","components":{"minecraft:charged_projectiles":[{"id":"minecraft:tipped_arrow","count":1,"components":{"minecraft:potion_contents":{"potion":"minecraft:harming"}}}]}}
execute if score @s duel_bolt_off matches 2 run item modify entity @s weapon.offhand {"type":"minecraft:set_components","components":{"minecraft:charged_projectiles":[{"id":"minecraft:tipped_arrow","count":1,"components":{"minecraft:potion_contents":{"potion":"minecraft:strong_harming"}}}]}}
