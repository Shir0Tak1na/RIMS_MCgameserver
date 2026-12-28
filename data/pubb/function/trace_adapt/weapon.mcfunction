# @s = 攻击者：PUBB 自制武器名（覆盖通用材质表认不出的那几种）
# trace:weapon 已经按原版材质填过一遍，这里只补/trace:data ctx.weapon 的自制名字
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"copper"}] run data modify storage trace:data ctx.weapon set value "铜锭刀"
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"iron"}] run data modify storage trace:data ctx.weapon set value "铁锭刀"
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"gold"}] run data modify storage trace:data ctx.weapon set value "金锭刀"
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"diamond"}] run data modify storage trace:data ctx.weapon set value "钻石锭刀"
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:firework_crossbow"}] run data modify storage trace:data ctx.weapon set value "烟花弩"
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:panzerfaust"}] run data modify storage trace:data ctx.weapon set value "铁拳火箭筒"
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run data modify storage trace:data ctx.weapon set value "诸葛连弩"
