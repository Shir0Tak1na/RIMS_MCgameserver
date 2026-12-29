# 刷新单个选手（@s）的 3 组普通箭并优先放回自定义 arrow1/arrow2/arrow3 槽位
clear @s minecraft:arrow
function rims:layout/ensure_uid
data modify storage rims:layout work.kit set value "duel_crossbow"
data modify storage rims:layout work.key set value "arrow1"
data modify storage rims:layout work.def set value "hotbar.6"
data modify storage rims:layout work.item set value "minecraft:arrow"
data modify storage rims:layout work.count set value 64
function rims:layout/place_item
data modify storage rims:layout work.key set value "arrow2"
data modify storage rims:layout work.def set value "hotbar.7"
data modify storage rims:layout work.item set value "minecraft:arrow"
data modify storage rims:layout work.count set value 64
function rims:layout/place_item
data modify storage rims:layout work.key set value "arrow3"
data modify storage rims:layout work.def set value "hotbar.8"
data modify storage rims:layout work.item set value "minecraft:arrow"
data modify storage rims:layout work.count set value 64
function rims:layout/place_item
