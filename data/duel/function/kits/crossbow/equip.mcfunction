# Kit 5：Crossbow 初始装备发放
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
# 主手槽 0：PUBB 诸葛连弩（已装填 32/32）
loot replace entity @s hotbar.0 loot pubb:item/repeater_crossbow
# 槽 1：不可破坏锋利 I 石剑；槽 2：不可破坏效率 V 石镐
item replace entity @s hotbar.1 with minecraft:stone_sword[minecraft:unbreakable={},minecraft:enchantments={"minecraft:sharpness":1}]
item replace entity @s hotbar.2 with minecraft:stone_pickaxe[minecraft:unbreakable={},minecraft:enchantments={"minecraft:efficiency":5}]
# 槽 3：3 金苹果；槽 4：3 颗珍珠
item replace entity @s hotbar.3 with minecraft:golden_apple 3
item replace entity @s hotbar.4 with minecraft:ender_pearl 3
# 5 个 PUBB 筑墙砖 + 3 组普通箭（192 支）
loot give @s loot pubb:item/wall_brick
loot give @s loot pubb:item/wall_brick
loot give @s loot pubb:item/wall_brick
loot give @s loot pubb:item/wall_brick
loot give @s loot pubb:item/wall_brick
give @s minecraft:arrow 192
