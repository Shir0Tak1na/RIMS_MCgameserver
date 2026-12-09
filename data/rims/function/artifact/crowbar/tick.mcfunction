# 撬棍：手持时给 +9 挖掘效率（最终 ×10），离手立即移除
attribute @s minecraft:mining_efficiency modifier remove rims:crowbar_efficiency
execute if items entity @s weapon.mainhand minecraft:diamond_pickaxe[minecraft:custom_data~{rims_artifact:"crowbar"}] run attribute @s minecraft:mining_efficiency modifier add rims:crowbar_efficiency 9 add_value
