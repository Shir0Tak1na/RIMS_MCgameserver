# 预览套件：duel_archer（所有物品带 rims_layout_item:1b 与 rims_layout_key 供保存时扫描）
data modify storage rims:layout work.kit set value "duel_archer"
data modify storage rims:layout work.key set value "bow"
data modify storage rims:layout work.def set value "hotbar.0"
data modify storage rims:layout work.item set value 'minecraft:bow[minecraft:item_name={"text":"力量 I 无限弓","color":"green"},minecraft:enchantment_glint_override=true,minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"bow"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "beef"
data modify storage rims:layout work.def set value "hotbar.1"
data modify storage rims:layout work.item set value 'minecraft:cooked_beef[minecraft:item_name={"text":"熟牛排 (x16)","color":"yellow"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"beef"}]'
data modify storage rims:layout work.count set value 16
function rims:layout/place_item
data modify storage rims:layout work.key set value "arrow"
data modify storage rims:layout work.def set value "hotbar.8"
data modify storage rims:layout work.item set value 'minecraft:arrow[minecraft:item_name={"text":"箭 (x1)","color":"white"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"arrow"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
