# 刷新单个选手（@s）的消耗品：3 颗珍珠 + 5 个筑墙砖 + 3 个金苹果（优先放回玩家自定义槽位）
clear @s minecraft:ender_pearl
clear @s minecraft:golden_apple
clear @s minecraft:nether_brick[minecraft:custom_data~{id:"rims:wall_brick"}]
function rims:layout/ensure_uid
data modify storage rims:layout work.kit set value "duel_crossbow"
data modify storage rims:layout work.key set value "gap"
data modify storage rims:layout work.def set value "hotbar.3"
data modify storage rims:layout work.item set value "minecraft:golden_apple"
data modify storage rims:layout work.count set value 3
function rims:layout/place_item
data modify storage rims:layout work.key set value "pearl"
data modify storage rims:layout work.def set value "hotbar.4"
data modify storage rims:layout work.item set value "minecraft:ender_pearl"
data modify storage rims:layout work.count set value 3
function rims:layout/place_item
data modify storage rims:layout work.key set value "wall_brick"
data modify storage rims:layout work.def set value "hotbar.5"
data modify storage rims:layout work.loot set value "pubb:item/wall_brick"
function rims:layout/place_loot
loot give @s loot pubb:item/wall_brick
loot give @s loot pubb:item/wall_brick
loot give @s loot pubb:item/wall_brick
loot give @s loot pubb:item/wall_brick
