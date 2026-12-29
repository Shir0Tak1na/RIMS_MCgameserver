# Kit 4：Archer 装备发放（铁套 + 无限力量弓 + 牛排，冒险模式；支持 rims:layout 自定义物品栏）
execute unless score #kit duel_tmp matches 4 run return 0
gamemode adventure @s
item replace entity @s armor.head with minecraft:iron_helmet[minecraft:unbreakable={}]
item replace entity @s armor.chest with minecraft:iron_chestplate[minecraft:unbreakable={}]
item replace entity @s armor.legs with minecraft:iron_leggings[minecraft:unbreakable={}]
item replace entity @s armor.feet with minecraft:iron_boots[minecraft:unbreakable={}]
function rims:layout/ensure_uid
data modify storage rims:layout work.kit set value "duel_archer"
data modify storage rims:layout work.key set value "bow"
data modify storage rims:layout work.def set value "hotbar.0"
data modify storage rims:layout work.item set value 'minecraft:bow[minecraft:unbreakable={},minecraft:enchantments={"minecraft:power":1,"minecraft:infinity":1}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "beef"
data modify storage rims:layout work.def set value "hotbar.1"
data modify storage rims:layout work.item set value "minecraft:cooked_beef"
data modify storage rims:layout work.count set value 16
function rims:layout/place_item
data modify storage rims:layout work.key set value "arrow"
data modify storage rims:layout work.def set value "hotbar.8"
data modify storage rims:layout work.item set value "minecraft:arrow"
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
