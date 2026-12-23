data remove storage pubb:ext drop.stack
execute if items entity @s weapon.mainhand * run data modify storage pubb:ext drop.stack set from entity @s equipment.mainhand
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s weapon.mainhand with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
data remove storage pubb:ext drop.stack
execute if items entity @s weapon.offhand * run data modify storage pubb:ext drop.stack set from entity @s equipment.offhand
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s weapon.offhand with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
data remove storage pubb:ext drop.stack
execute if items entity @s armor.head * run data modify storage pubb:ext drop.stack set from entity @s equipment.head
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s armor.head with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
data remove storage pubb:ext drop.stack
execute if items entity @s armor.chest * run data modify storage pubb:ext drop.stack set from entity @s equipment.chest
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s armor.chest with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
data remove storage pubb:ext drop.stack
execute if items entity @s armor.legs * run data modify storage pubb:ext drop.stack set from entity @s equipment.legs
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s armor.legs with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
data remove storage pubb:ext drop.stack
execute if items entity @s armor.feet * run data modify storage pubb:ext drop.stack set from entity @s equipment.feet
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s armor.feet with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
