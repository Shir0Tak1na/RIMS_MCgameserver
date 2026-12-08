# 消耗 1 枚背包里的烟花火箭，并用 loot replace 重新装填烟花弩
clear @s minecraft:firework_rocket 1
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:firework_crossbow"}] run loot replace entity @s weapon.mainhand loot rims:item/firework_crossbow
execute if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:firework_crossbow"}] run loot replace entity @s weapon.offhand loot rims:item/firework_crossbow
