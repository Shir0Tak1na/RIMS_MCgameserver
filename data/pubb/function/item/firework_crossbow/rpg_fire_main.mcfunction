# 主手铁拳：发射火球，然后只消耗主手那一支
# 修：以前这里连着两行 item replace，把副手的物品也一起换成空气 —— 双持时副手的东西会凭空消失
function pubb:item/firework_crossbow/rpg_launch
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:firework_crossbow"}] run item replace entity @s weapon.mainhand with minecraft:air
