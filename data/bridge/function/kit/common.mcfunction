# 战桥两队共用的 6 件物品（按玩家 rims:layout 布局发放，未自定义时沿用默认顺序）
# 调用前提：已执行 clear @s、rims:layout/ensure_uid 且已设置 work.kit="bridge" 并放好队伍羊毛
data modify storage rims:layout work.key set value "sword"
data modify storage rims:layout work.def set value "hotbar.1"
data modify storage rims:layout work.loot set value "bridge:kit/sword"
function rims:layout/place_loot
# 弓带冲击 I（走战利品表，与木剑的击退同一种写法）
data modify storage rims:layout work.key set value "bow"
data modify storage rims:layout work.def set value "hotbar.2"
data modify storage rims:layout work.loot set value "bridge:kit/bow"
function rims:layout/place_loot
data modify storage rims:layout work.key set value "arrow"
data modify storage rims:layout work.def set value "hotbar.3"
data modify storage rims:layout work.item set value "minecraft:arrow"
data modify storage rims:layout work.count set value 3
function rims:layout/place_item
data modify storage rims:layout work.key set value "shears"
data modify storage rims:layout work.def set value "hotbar.4"
data modify storage rims:layout work.item set value "minecraft:shears"
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "bread"
data modify storage rims:layout work.def set value "hotbar.5"
data modify storage rims:layout work.item set value "minecraft:bread"
data modify storage rims:layout work.count set value 4
function rims:layout/place_item
data modify storage rims:layout work.key set value "gap"
data modify storage rims:layout work.def set value "hotbar.6"
data modify storage rims:layout work.item set value "minecraft:golden_apple"
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
