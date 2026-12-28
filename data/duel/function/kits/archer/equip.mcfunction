# Kit 4：Archer 装备发放（铁套 + 无限力量弓 + 牛排，冒险模式）
execute unless score #kit duel_tmp matches 4 run return 0
gamemode adventure @s
item replace entity @s armor.head with minecraft:iron_helmet[minecraft:unbreakable={}]
item replace entity @s armor.chest with minecraft:iron_chestplate[minecraft:unbreakable={}]
item replace entity @s armor.legs with minecraft:iron_leggings[minecraft:unbreakable={}]
item replace entity @s armor.feet with minecraft:iron_boots[minecraft:unbreakable={}]
item replace entity @s hotbar.0 with minecraft:bow[minecraft:unbreakable={},minecraft:enchantments={"minecraft:power":1,"minecraft:infinity":1}]
item replace entity @s hotbar.1 with minecraft:cooked_beef 16
item replace entity @s hotbar.8 with minecraft:arrow 1
