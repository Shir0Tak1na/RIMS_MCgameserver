# (macro) 升级单个选手（@s）的石剑并优先放回自定义 sword 槽位
clear @s minecraft:stone_sword
function rims:layout/ensure_uid
data modify storage rims:layout work.kit set value "duel_crossbow"
data modify storage rims:layout work.key set value "sword"
data modify storage rims:layout work.def set value "hotbar.1"
$data modify storage rims:layout work.item set value 'minecraft:stone_sword[minecraft:unbreakable={},minecraft:enchantments={"minecraft:sharpness":$(lv)}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
