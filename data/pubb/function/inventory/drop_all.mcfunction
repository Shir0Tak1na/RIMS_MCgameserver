kill @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3]
summon minecraft:chest_minecart ~ ~ ~ {Tags:["rims_drop_tmp"],NoGravity:1b,Invulnerable:1b}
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
data remove storage pubb:ext drop.stack
execute if items entity @s weapon.offhand * run data modify storage pubb:ext drop.stack set from entity @s equipment.offhand
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s weapon.offhand with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
data remove storage pubb:ext drop.stack
execute if items entity @s hotbar.0 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s hotbar.0
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s hotbar.0 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s hotbar.1 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s hotbar.1
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s hotbar.1 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s hotbar.2 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s hotbar.2
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s hotbar.2 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s hotbar.3 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s hotbar.3
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s hotbar.3 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s hotbar.4 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s hotbar.4
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s hotbar.4 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s hotbar.5 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s hotbar.5
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s hotbar.5 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s hotbar.6 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s hotbar.6
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s hotbar.6 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s hotbar.7 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s hotbar.7
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s hotbar.7 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s hotbar.8 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s hotbar.8
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s hotbar.8 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.0 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.0
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.0 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.1 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.1
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.1 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.2 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.2
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.2 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.3 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.3
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.3 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.4 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.4
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.4 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.5 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.5
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.5 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.6 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.6
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.6 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.7 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.7
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.7 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.8 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.8
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.8 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.9 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.9
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.9 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.10 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.10
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.10 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.11 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.11
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.11 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.12 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.12
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.12 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.13 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.13
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.13 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.14 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.14
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.14 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.15 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.15
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.15 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.16 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.16
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.16 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.17 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.17
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.17 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.18 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.18
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.18 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.19 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.19
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.19 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.20 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.20
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.20 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.21 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.21
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.21 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.22 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.22
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.22 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.23 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.23
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.23 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.24 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.24
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.24 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.25 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.25
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.25 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
data remove storage pubb:ext drop.stack
execute if items entity @s inventory.26 * run item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 from entity @s inventory.26
execute if items entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 * run data modify storage pubb:ext drop.stack set from entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] Items[0]
data remove storage pubb:ext drop.stack.Slot
execute if data storage pubb:ext drop.stack run function pubb:inventory/drop_stack with storage pubb:ext drop
execute if data storage pubb:ext drop.stack if entity @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] run item replace entity @s inventory.26 with minecraft:air
tag @e[type=minecraft:item,tag=rims_drop_ready,distance=..1] remove rims_drop_ready
item replace entity @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3,limit=1] container.0 with minecraft:air
kill @e[type=minecraft:chest_minecart,tag=rims_drop_tmp,distance=..3]
