# Kit 5：Crossbow 初始装备发放（支持 rims:layout 自定义物品栏）
# 诸葛连弩(32发) + 蓝/红不可破坏皮套 + 效率V石镐 + 锋利I石剑 + 3组箭 + 5筑墙砖 + 3珍珠 + 3金苹果
execute unless score #kit duel_tmp matches 5 run return 0
gamemode survival @s
# 重置 PUBB 诸葛连弩与筑墙砖的跨局成就与弹匣
advancement revoke @s only pubb:player/shot_repeater_crossbow
advancement revoke @s only pubb:player/consumed_wall_brick
scoreboard players set @s rims_ammo 32
scoreboard players set @s duel_bolt 0
scoreboard players set @s duel_bolt_off 0
# 不可破坏皮革套：P1 蓝色（#3C44AA = 3949738），P2 红色（#B02E26 = 11546150）
execute if entity @s[tag=duel_p1] run item replace entity @s armor.head with minecraft:leather_helmet[minecraft:unbreakable={},minecraft:dyed_color=3949738]
execute if entity @s[tag=duel_p1] run item replace entity @s armor.chest with minecraft:leather_chestplate[minecraft:unbreakable={},minecraft:dyed_color=3949738]
execute if entity @s[tag=duel_p1] run item replace entity @s armor.legs with minecraft:leather_leggings[minecraft:unbreakable={},minecraft:dyed_color=3949738]
execute if entity @s[tag=duel_p1] run item replace entity @s armor.feet with minecraft:leather_boots[minecraft:unbreakable={},minecraft:dyed_color=3949738]
execute if entity @s[tag=duel_p2] run item replace entity @s armor.head with minecraft:leather_helmet[minecraft:unbreakable={},minecraft:dyed_color=11546150]
execute if entity @s[tag=duel_p2] run item replace entity @s armor.chest with minecraft:leather_chestplate[minecraft:unbreakable={},minecraft:dyed_color=11546150]
execute if entity @s[tag=duel_p2] run item replace entity @s armor.legs with minecraft:leather_leggings[minecraft:unbreakable={},minecraft:dyed_color=11546150]
execute if entity @s[tag=duel_p2] run item replace entity @s armor.feet with minecraft:leather_boots[minecraft:unbreakable={},minecraft:dyed_color=11546150]
# 按玩家 rims:layout 布局发放武器与补给
function rims:layout/ensure_uid
data modify storage rims:layout work.kit set value "duel_crossbow"
data modify storage rims:layout work.key set value "crossbow"
data modify storage rims:layout work.def set value "hotbar.0"
data modify storage rims:layout work.loot set value "pubb:item/repeater_crossbow"
function rims:layout/place_loot
data modify storage rims:layout work.key set value "sword"
data modify storage rims:layout work.def set value "hotbar.1"
data modify storage rims:layout work.item set value 'minecraft:stone_sword[minecraft:unbreakable={},minecraft:enchantments={"minecraft:sharpness":1}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "pickaxe"
data modify storage rims:layout work.def set value "hotbar.2"
data modify storage rims:layout work.item set value 'minecraft:stone_pickaxe[minecraft:unbreakable={},minecraft:enchantments={"minecraft:efficiency":5}]'
data modify storage rims:layout work.count set value 1
function rims:layout/place_item
data modify storage rims:layout work.key set value "gap"
data modify storage rims:layout work.def set value "hotbar.3"
data modify storage rims:layout work.item set value "minecraft:golden_apple"
data modify storage rims:layout work.count set value 3
function rims:layout/place_item
data modify storage rims:layout work.key set value "pearl"
data modify storage rims:layout work.def set value "hotbar.4"
data modify storage rims:layout work.item set value "minecraft:ender_pearl"
data modify storage rims:layout work.count set value 3
function rims:layout/place_item
# 5 个 PUBB 筑墙砖：先放 1 个到自定义槽位，再 loot give 4 个自动堆叠到该槽
data modify storage rims:layout work.key set value "wall_brick"
data modify storage rims:layout work.def set value "hotbar.5"
data modify storage rims:layout work.loot set value "pubb:item/wall_brick"
function rims:layout/place_loot
loot give @s loot pubb:item/wall_brick
loot give @s loot pubb:item/wall_brick
loot give @s loot pubb:item/wall_brick
loot give @s loot pubb:item/wall_brick
# 3 组普通箭（192 支）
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
