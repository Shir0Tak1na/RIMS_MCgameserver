# Kit 3：BuildUHC 装备发放（生存模式允许搭方块与倒水岩浆；关闭自然回血，仅靠金苹果回血；支持 rims:layout 自定义物品栏）
execute unless score #kit duel_tmp matches 3 run return 0
data modify storage rims:gr req set value {rule:"natural_health_regeneration",owner:"duel",val:"false"}
function rims:gamerule/acquire with storage rims:gr req
gamemode survival @s
item replace entity @s armor.head with minecraft:diamond_helmet[minecraft:unbreakable={},minecraft:enchantments={"minecraft:protection":2}]
item replace entity @s armor.chest with minecraft:diamond_chestplate[minecraft:unbreakable={},minecraft:enchantments={"minecraft:protection":2}]
item replace entity @s armor.legs with minecraft:diamond_leggings[minecraft:unbreakable={},minecraft:enchantments={"minecraft:protection":2}]
item replace entity @s armor.feet with minecraft:diamond_boots[minecraft:unbreakable={},minecraft:enchantments={"minecraft:protection":2}]
function rims:layout/ensure_uid
data modify storage rims:layout work.kit set value "duel_builduhc"
data modify storage rims:layout work.key set value "sword"
data modify storage rims:layout work.def set value "hotbar.0"
data modify storage rims:layout work.item set value 'minecraft:diamond_sword[minecraft:unbreakable={},minecraft:enchantments={"minecraft:sharpness":2}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "bow"
data modify storage rims:layout work.def set value "hotbar.1"
data modify storage rims:layout work.item set value 'minecraft:bow[minecraft:unbreakable={},minecraft:enchantments={"minecraft:power":2}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "axe"
data modify storage rims:layout work.def set value "hotbar.2"
data modify storage rims:layout work.item set value "minecraft:diamond_axe[minecraft:unbreakable={}]"
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "pickaxe"
data modify storage rims:layout work.def set value "hotbar.3"
data modify storage rims:layout work.item set value 'minecraft:diamond_pickaxe[minecraft:unbreakable={},minecraft:enchantments={"minecraft:efficiency":3}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "gap"
data modify storage rims:layout work.def set value "hotbar.4"
data modify storage rims:layout work.item set value "minecraft:golden_apple"
data modify storage rims:layout work.count set value 6
function rims:layout/place_item
data modify storage rims:layout work.key set value "water1"
data modify storage rims:layout work.def set value "hotbar.5"
data modify storage rims:layout work.item set value "minecraft:water_bucket"
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "lava1"
data modify storage rims:layout work.def set value "hotbar.6"
data modify storage rims:layout work.item set value "minecraft:lava_bucket"
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "cobble"
data modify storage rims:layout work.def set value "hotbar.7"
data modify storage rims:layout work.item set value "minecraft:cobblestone"
data modify storage rims:layout work.count set value 64
function rims:layout/place_item
data modify storage rims:layout work.key set value "planks"
data modify storage rims:layout work.def set value "hotbar.8"
data modify storage rims:layout work.item set value "minecraft:oak_planks"
data modify storage rims:layout work.count set value 64
function rims:layout/place_item
data modify storage rims:layout work.key set value "arrow"
data modify storage rims:layout work.def set value "inventory.0"
data modify storage rims:layout work.item set value "minecraft:arrow"
data modify storage rims:layout work.count set value 24
function rims:layout/place_item
data modify storage rims:layout work.key set value "water2"
data modify storage rims:layout work.def set value "inventory.1"
data modify storage rims:layout work.item set value "minecraft:water_bucket"
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "lava2"
data modify storage rims:layout work.def set value "inventory.2"
data modify storage rims:layout work.item set value "minecraft:lava_bucket"
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "beef"
data modify storage rims:layout work.def set value "inventory.3"
data modify storage rims:layout work.item set value "minecraft:cooked_beef"
data modify storage rims:layout work.count set value 16
function rims:layout/place_item
