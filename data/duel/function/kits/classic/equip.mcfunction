# Kit 1：Classic 装备发放（不可破坏，冒险模式防拆场地；支持 rims:layout 自定义物品栏）
execute unless score #kit duel_tmp matches 1 run return 0
gamemode adventure @s
item replace entity @s armor.head with minecraft:iron_helmet[minecraft:unbreakable={}]
item replace entity @s armor.chest with minecraft:iron_chestplate[minecraft:unbreakable={}]
item replace entity @s armor.legs with minecraft:iron_leggings[minecraft:unbreakable={}]
item replace entity @s armor.feet with minecraft:iron_boots[minecraft:unbreakable={}]
function rims:layout/ensure_uid
data modify storage rims:layout work.kit set value "duel_classic"
data modify storage rims:layout work.key set value "sword"
data modify storage rims:layout work.def set value "hotbar.0"
data modify storage rims:layout work.item set value "minecraft:iron_sword[minecraft:unbreakable={}]"
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "axe"
data modify storage rims:layout work.def set value "hotbar.1"
data modify storage rims:layout work.item set value "minecraft:iron_axe[minecraft:unbreakable={}]"
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "beef"
data modify storage rims:layout work.def set value "hotbar.2"
data modify storage rims:layout work.item set value "minecraft:cooked_beef"
data modify storage rims:layout work.count set value 16
function rims:layout/place_item
data modify storage rims:layout work.key set value "shield"
data modify storage rims:layout work.def set value "weapon.offhand"
data modify storage rims:layout work.item set value "minecraft:shield[minecraft:unbreakable={}]"
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
