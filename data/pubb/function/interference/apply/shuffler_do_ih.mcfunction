item replace block ~ ~20 ~ container.0 with minecraft:air
$item replace block ~ ~20 ~ container.0 from entity @s inventory.$(a)
$item replace entity @s inventory.$(a) with minecraft:air
$execute if items entity @s hotbar.$(b) * run item replace entity @s inventory.$(a) from entity @s hotbar.$(b)
$item replace entity @s hotbar.$(b) from block ~ ~20 ~ container.0
