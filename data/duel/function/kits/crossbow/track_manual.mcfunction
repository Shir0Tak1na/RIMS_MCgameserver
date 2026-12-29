# Duel 专用：每 tick 分别记录主/副手连弩当前已装填的实际弹种，弹匣连发期间也持续跟踪（另一只手可能装着不同弹种）。
# 0=普通箭 1=瞬间伤害 I 药箭 2=瞬间伤害 II 药箭 3=光灵箭；主手记 @s duel_bolt，副手记 @s duel_bolt_off。
# 两只手各自独立跟踪：双持时无论哪只手开火都按对应手的弹种回装，互不覆盖。inspect_* 遇到空弩/正在上膛会直接返回，不覆盖上次记录。
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run function duel:kits/crossbow/inspect_main
execute if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run function duel:kits/crossbow/inspect_off
