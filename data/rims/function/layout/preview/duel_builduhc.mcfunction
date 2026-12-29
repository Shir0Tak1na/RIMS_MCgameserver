# 预览套件：duel_builduhc（所有物品带 rims_layout_item:1b 与 rims_layout_key 供保存时扫描）
data modify storage rims:layout work.kit set value "duel_builduhc"
data modify storage rims:layout work.key set value "sword"
data modify storage rims:layout work.def set value "hotbar.0"
data modify storage rims:layout work.item set value 'minecraft:diamond_sword[minecraft:item_name={"text":"锋利 II 钻石剑","color":"aqua"},minecraft:enchantment_glint_override=true,minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"sword"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "bow"
data modify storage rims:layout work.def set value "hotbar.1"
data modify storage rims:layout work.item set value 'minecraft:bow[minecraft:item_name={"text":"力量 II 弓","color":"aqua"},minecraft:enchantment_glint_override=true,minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"bow"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "axe"
data modify storage rims:layout work.def set value "hotbar.2"
data modify storage rims:layout work.item set value 'minecraft:diamond_axe[minecraft:item_name={"text":"钻石斧","color":"aqua"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"axe"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "pickaxe"
data modify storage rims:layout work.def set value "hotbar.3"
data modify storage rims:layout work.item set value 'minecraft:diamond_pickaxe[minecraft:item_name={"text":"效率 III 钻石镐","color":"aqua"},minecraft:enchantment_glint_override=true,minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"pickaxe"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "gap"
data modify storage rims:layout work.def set value "hotbar.4"
data modify storage rims:layout work.item set value 'minecraft:golden_apple[minecraft:item_name={"text":"金苹果 (x6)","color":"gold"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"gap"}]'
data modify storage rims:layout work.count set value 6
function rims:layout/place_item
data modify storage rims:layout work.key set value "water1"
data modify storage rims:layout work.def set value "hotbar.5"
data modify storage rims:layout work.item set value 'minecraft:water_bucket[minecraft:item_name={"text":"水桶 #1","color":"blue"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"water1"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "lava1"
data modify storage rims:layout work.def set value "hotbar.6"
data modify storage rims:layout work.item set value 'minecraft:lava_bucket[minecraft:item_name={"text":"岩浆桶 #1","color":"red"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"lava1"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "cobble"
data modify storage rims:layout work.def set value "hotbar.7"
data modify storage rims:layout work.item set value 'minecraft:cobblestone[minecraft:item_name={"text":"圆石 (x64)","color":"gray"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"cobble"}]'
data modify storage rims:layout work.count set value 64
function rims:layout/place_item
data modify storage rims:layout work.key set value "planks"
data modify storage rims:layout work.def set value "hotbar.8"
data modify storage rims:layout work.item set value 'minecraft:oak_planks[minecraft:item_name={"text":"橡木板 (x64)","color":"yellow"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"planks"}]'
data modify storage rims:layout work.count set value 64
function rims:layout/place_item
data modify storage rims:layout work.key set value "arrow"
data modify storage rims:layout work.def set value "inventory.0"
data modify storage rims:layout work.item set value 'minecraft:arrow[minecraft:item_name={"text":"箭 (x24)","color":"white"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"arrow"}]'
data modify storage rims:layout work.count set value 24
function rims:layout/place_item
data modify storage rims:layout work.key set value "water2"
data modify storage rims:layout work.def set value "inventory.1"
data modify storage rims:layout work.item set value 'minecraft:water_bucket[minecraft:item_name={"text":"水桶 #2","color":"blue"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"water2"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "lava2"
data modify storage rims:layout work.def set value "inventory.2"
data modify storage rims:layout work.item set value 'minecraft:lava_bucket[minecraft:item_name={"text":"岩浆桶 #2","color":"red"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"lava2"}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "beef"
data modify storage rims:layout work.def set value "inventory.3"
data modify storage rims:layout work.item set value 'minecraft:cooked_beef[minecraft:item_name={"text":"熟牛排 (x16)","color":"yellow"},minecraft:custom_data={rims_layout_item:1b,rims_layout_key:"beef"}]'
data modify storage rims:layout work.count set value 16
function rims:layout/place_item
