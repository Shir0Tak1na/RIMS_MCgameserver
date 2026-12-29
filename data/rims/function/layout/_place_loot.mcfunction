$execute unless items entity @s $(slot) * store success score #placed rims_layout run loot replace entity @s $(slot) loot $(loot)
$execute unless score #placed rims_layout matches 1 run loot give @s loot $(loot)
