# 烟花弩只允许装填烟花火箭：主手烟花弩且装填了非烟花（且确实有装填物）时，卸下并返还一支箭
# 注意：原版弩默认带空列表 charged_projectiles，必须用 [0] 判断“非空”，否则会每 tick 卸下一次、无限返箭
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:firework_crossbow"}] if data entity @s SelectedItem.components."minecraft:charged_projectiles"[0] unless data entity @s SelectedItem.components."minecraft:charged_projectiles"[{id:"minecraft:firework_rocket"}] run function rims:item/firework_crossbow/unload
