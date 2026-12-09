# 弹匣打空：换回空弩状态（无装填），避免“没弹匣还能射出第 33 发”
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run loot replace entity @s weapon.mainhand loot rims:item/repeater_crossbow
execute if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run loot replace entity @s weapon.offhand loot rims:item/repeater_crossbow
title @s actionbar {"text":"诸葛连弩：弹匣已空。","color":"#ff5a5a"}
