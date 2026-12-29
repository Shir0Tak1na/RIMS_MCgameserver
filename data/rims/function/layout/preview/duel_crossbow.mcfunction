# 预览套件：duel_crossbow（所有物品带 rims_layout_item:1b 与 rims_layout_key 供保存时扫描）
data modify storage rims:layout work.kit set value "duel_crossbow"
data modify storage rims:layout work.key set value "crossbow"
data modify storage rims:layout work.def set value "hotbar.0"
data modify storage rims:layout work.item set value 'minecraft:crossbow[minecraft:item_name={"text":"诸葛连弩","color":"aqua"},minecraft:enchantment_glint_override=true,minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"crossbow"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "sword"
data modify storage rims:layout work.def set value "hotbar.1"
data modify storage rims:layout work.item set value 'minecraft:stone_sword[minecraft:item_name={"text":"锋利石剑","color":"yellow"},minecraft:enchantment_glint_override=true,minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"sword"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "pickaxe"
data modify storage rims:layout work.def set value "hotbar.2"
data modify storage rims:layout work.item set value 'minecraft:stone_pickaxe[minecraft:item_name={"text":"效率 V 石镐","color":"gray"},minecraft:enchantment_glint_override=true,minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"pickaxe"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "gap"
data modify storage rims:layout work.def set value "hotbar.3"
data modify storage rims:layout work.item set value 'minecraft:golden_apple[minecraft:item_name={"text":"金苹果 (x3)","color":"gold"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"gap"}]'
data modify storage rims:layout work.count set value 3
function rims:layout/place_item
data modify storage rims:layout work.key set value "pearl"
data modify storage rims:layout work.def set value "hotbar.4"
data modify storage rims:layout work.item set value 'minecraft:ender_pearl[minecraft:item_name={"text":"末影珍珠 (x3)","color":"dark_aqua"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"pearl"}]'
data modify storage rims:layout work.count set value 3
function rims:layout/place_item
data modify storage rims:layout work.key set value "wall_brick"
data modify storage rims:layout work.def set value "hotbar.5"
data modify storage rims:layout work.item set value 'minecraft:nether_brick[minecraft:item_name={"text":"筑墙砖 (x5)","color":"light_purple"},minecraft:enchantment_glint_override=true,minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"wall_brick"}]'
data modify storage rims:layout work.count set value 5
function rims:layout/place_item
data modify storage rims:layout work.key set value "arrow1"
data modify storage rims:layout work.def set value "hotbar.6"
data modify storage rims:layout work.item set value 'minecraft:arrow[minecraft:item_name={"text":"普通箭 #1 (x64)","color":"white"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"arrow1"}]'
data modify storage rims:layout work.count set value 64
function rims:layout/place_item
data modify storage rims:layout work.key set value "arrow2"
data modify storage rims:layout work.def set value "hotbar.7"
data modify storage rims:layout work.item set value 'minecraft:arrow[minecraft:item_name={"text":"普通箭 #2 (x64)","color":"white"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"arrow2"}]'
data modify storage rims:layout work.count set value 64
function rims:layout/place_item
data modify storage rims:layout work.key set value "arrow3"
data modify storage rims:layout work.def set value "hotbar.8"
data modify storage rims:layout work.item set value 'minecraft:arrow[minecraft:item_name={"text":"普通箭 #3 (x64)","color":"white"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"arrow3"}]'
data modify storage rims:layout work.count set value 64
function rims:layout/place_item
