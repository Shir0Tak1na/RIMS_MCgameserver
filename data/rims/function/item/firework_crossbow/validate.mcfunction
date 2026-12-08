# 烟花弩只允许装填烟花火箭：主手拿着烟花弩且装填的不是烟花时，卸下并返还一支箭
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:firework_crossbow"}] if data entity @s SelectedItem.components."minecraft:charged_projectiles" unless data entity @s SelectedItem.components."minecraft:charged_projectiles"[{id:"minecraft:firework_rocket"}] run function rims:item/firework_crossbow/unload
