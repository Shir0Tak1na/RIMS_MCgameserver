$execute unless items entity @s $(slot) * store success score #placed rims_layout run item replace entity @s $(slot) with $(item) $(count)
$execute unless score #placed rims_layout matches 1 run give @s $(item) $(count)
