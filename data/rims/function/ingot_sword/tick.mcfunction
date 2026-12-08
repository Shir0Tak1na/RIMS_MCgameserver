# 锭刀：手持对应锭刀时，按背包里该锭的数量给玩家加攻击力
# 1.21.5 玩家 NBT 没有 SelectedItem 了，用手持物品谓词判断
scoreboard players set #const20 rims_game 20
scoreboard players set #const10 rims_game 10
attribute @s minecraft:attack_damage modifier remove rims:ingot_sword
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"copper"}] run function rims:ingot_sword/copper
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"iron"}] run function rims:ingot_sword/iron
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"gold"}] run function rims:ingot_sword/gold
execute if items entity @s weapon.mainhand minecraft:wooden_sword[minecraft:custom_data~{rims_ingot_sword:"diamond"}] run function rims:ingot_sword/diamond
