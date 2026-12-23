$execute in swon:arena run forceload add $(x) $(z)
$execute in swon:arena positioned $(x) 200 $(z) positioned over motion_blocking_no_leaves run tp @s ~ ~40 ~ 180 0
effect clear @s minecraft:levitation
effect give @s minecraft:slow_falling 40 0 true
tag @s add swon_skydiving
particle minecraft:cloud ~ ~ ~ 0.6 0.6 0.6 0.02 30 force
