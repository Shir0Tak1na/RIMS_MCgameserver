# 副手铁拳：发射火球，然后只消耗副手那一支（主手物品原样保留）
# 修：以前这里连着两行 item replace，把主手的物品也一起换成空气
function rims:item/firework_crossbow/rpg_launch
execute if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:firework_crossbow"}] run item replace entity @s weapon.offhand with minecraft:air
