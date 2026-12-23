item replace block ~ ~20 ~ container.0 with minecraft:air
$item replace block ~ ~20 ~ container.0 from entity @s inventory.$(a)
$item replace entity @s inventory.$(a) with minecraft:air
$execute if items entity @s inventory.$(b) * run item replace entity @s inventory.$(a) from entity @s inventory.$(b)
$item replace entity @s inventory.$(b) from block ~ ~20 ~ container.0
