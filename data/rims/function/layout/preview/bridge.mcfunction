# 预览套件：bridge（所有物品带 rims_layout_item:1b 与 rims_layout_key 供保存时扫描）
data modify storage rims:layout work.kit set value "bridge"
data modify storage rims:layout work.key set value "wool"
data modify storage rims:layout work.def set value "hotbar.0"
data modify storage rims:layout work.item set value 'minecraft:white_wool[minecraft:item_name={"text":"队伍羊毛 (x64)","color":"aqua"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"wool"}]'
data modify storage rims:layout work.count set value 64
function rims:layout/place_item
data modify storage rims:layout work.key set value "sword"
data modify storage rims:layout work.def set value "hotbar.1"
data modify storage rims:layout work.item set value 'minecraft:wooden_sword[minecraft:item_name={"text":"击退 II 木剑","color":"gold"},minecraft:enchantment_glint_override=true,minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"sword"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "bow"
data modify storage rims:layout work.def set value "hotbar.2"
data modify storage rims:layout work.item set value 'minecraft:bow[minecraft:item_name={"text":"冲击 I 弓","color":"gold"},minecraft:enchantment_glint_override=true,minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"bow"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "arrow"
data modify storage rims:layout work.def set value "hotbar.3"
data modify storage rims:layout work.item set value 'minecraft:arrow[minecraft:item_name={"text":"箭 (x3)","color":"white"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"arrow"}]'
data modify storage rims:layout work.count set value 3
function rims:layout/place_item
data modify storage rims:layout work.key set value "shears"
data modify storage rims:layout work.def set value "hotbar.4"
data modify storage rims:layout work.item set value 'minecraft:shears[minecraft:item_name={"text":"剪刀","color":"white"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"shears"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "bread"
data modify storage rims:layout work.def set value "hotbar.5"
data modify storage rims:layout work.item set value 'minecraft:bread[minecraft:item_name={"text":"面包 (x4)","color":"yellow"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"bread"}]'
data modify storage rims:layout work.count set value 4
function rims:layout/place_item
data modify storage rims:layout work.key set value "gap"
data modify storage rims:layout work.def set value "hotbar.6"
data modify storage rims:layout work.item set value 'minecraft:golden_apple[minecraft:item_name={"text":"金苹果","color":"gold"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"gap"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
