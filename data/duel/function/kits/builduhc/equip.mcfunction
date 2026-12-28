# Kit 3：BuildUHC 装备发放（生存模式允许搭方块与倒水岩浆；关闭自然回血，仅靠金苹果回血）
execute unless score #kit duel_tmp matches 3 run return 0
execute unless score #regen_saved duel_tmp matches 1 store result score #old_regen duel_tmp run gamerule natural_health_regeneration
scoreboard players set #regen_saved duel_tmp 1
gamerule natural_health_regeneration false
gamemode survival @s
item replace entity @s armor.head with minecraft:diamond_helmet[minecraft:unbreakable={},minecraft:enchantments={"minecraft:protection":2}]
item replace entity @s armor.chest with minecraft:diamond_chestplate[minecraft:unbreakable={},minecraft:enchantments={"minecraft:protection":2}]
item replace entity @s armor.legs with minecraft:diamond_leggings[minecraft:unbreakable={},minecraft:enchantments={"minecraft:protection":2}]
item replace entity @s armor.feet with minecraft:diamond_boots[minecraft:unbreakable={},minecraft:enchantments={"minecraft:protection":2}]
item replace entity @s hotbar.0 with minecraft:diamond_sword[minecraft:unbreakable={},minecraft:enchantments={"minecraft:sharpness":2}]
item replace entity @s hotbar.1 with minecraft:bow[minecraft:unbreakable={},minecraft:enchantments={"minecraft:power":2}]
item replace entity @s hotbar.2 with minecraft:diamond_axe[minecraft:unbreakable={}]
item replace entity @s hotbar.3 with minecraft:diamond_pickaxe[minecraft:unbreakable={},minecraft:enchantments={"minecraft:efficiency":3}]
item replace entity @s hotbar.4 with minecraft:golden_apple 6
item replace entity @s hotbar.5 with minecraft:water_bucket
item replace entity @s hotbar.6 with minecraft:lava_bucket
item replace entity @s hotbar.7 with minecraft:cobblestone 64
item replace entity @s hotbar.8 with minecraft:oak_planks 64
give @s minecraft:arrow 24
give @s minecraft:water_bucket 1
give @s minecraft:lava_bucket 1
give @s minecraft:cooked_beef 16
