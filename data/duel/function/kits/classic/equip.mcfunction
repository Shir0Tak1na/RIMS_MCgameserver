# Kit 1：Classic 装备发放（不可破坏，冒险模式防拆场地）
execute unless score #kit duel_tmp matches 1 run return 0
gamemode adventure @s
item replace entity @s armor.head with minecraft:iron_helmet[minecraft:unbreakable={}]
item replace entity @s armor.chest with minecraft:iron_chestplate[minecraft:unbreakable={}]
item replace entity @s armor.legs with minecraft:iron_leggings[minecraft:unbreakable={}]
item replace entity @s armor.feet with minecraft:iron_boots[minecraft:unbreakable={}]
item replace entity @s weapon.offhand with minecraft:shield[minecraft:unbreakable={}]
item replace entity @s hotbar.0 with minecraft:iron_sword[minecraft:unbreakable={}]
item replace entity @s hotbar.1 with minecraft:iron_axe[minecraft:unbreakable={}]
item replace entity @s hotbar.2 with minecraft:cooked_beef 16
