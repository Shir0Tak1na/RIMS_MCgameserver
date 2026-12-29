# 预览套件：duel_classic（所有物品带 rims_layout_item:1b 与 rims_layout_key 供保存时扫描）
data modify storage rims:layout work.kit set value "duel_classic"
data modify storage rims:layout work.key set value "sword"
data modify storage rims:layout work.def set value "hotbar.0"
data modify storage rims:layout work.item set value 'minecraft:iron_sword[minecraft:item_name={"text":"铁剑","color":"aqua"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"sword"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "axe"
data modify storage rims:layout work.def set value "hotbar.1"
data modify storage rims:layout work.item set value 'minecraft:iron_axe[minecraft:item_name={"text":"铁斧","color":"aqua"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"axe"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "beef"
data modify storage rims:layout work.def set value "hotbar.2"
data modify storage rims:layout work.item set value 'minecraft:cooked_beef[minecraft:item_name={"text":"熟牛排 (x16)","color":"yellow"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"beef"}]'
data modify storage rims:layout work.count set value 16
function rims:layout/place_item
data modify storage rims:layout work.key set value "shield"
data modify storage rims:layout work.def set value "weapon.offhand"
data modify storage rims:layout work.item set value 'minecraft:shield[minecraft:item_name={"text":"盾牌","color":"aqua"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"shield"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
