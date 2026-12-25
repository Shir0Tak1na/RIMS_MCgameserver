# 装不下的背包后 14 格（inventory.13~26 = NBT Slot 22~35）作为掉落物散在箱子上面
execute if data entity @s Inventory[{Slot:22b}] run data modify storage pubb:drop v set from entity @s Inventory[{Slot:22b}]
execute if data entity @s Inventory[{Slot:22b}] run data remove storage pubb:drop v.Slot
execute in pubb:arena run execute if data entity @s Inventory[{Slot:22b}] run summon minecraft:item ~ ~1 ~ {Item:{id:"minecraft:stone",count:1},Tags:["corpse_drop"],PickupDelay:10s}
execute in pubb:arena run execute if data entity @s Inventory[{Slot:22b}] run data modify entity @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] Item set from storage pubb:drop v
execute in pubb:arena run execute if data entity @s Inventory[{Slot:22b}] run tag @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] remove corpse_drop
execute if data entity @s Inventory[{Slot:23b}] run data modify storage pubb:drop v set from entity @s Inventory[{Slot:23b}]
execute if data entity @s Inventory[{Slot:23b}] run data remove storage pubb:drop v.Slot
execute in pubb:arena run execute if data entity @s Inventory[{Slot:23b}] run summon minecraft:item ~ ~1 ~ {Item:{id:"minecraft:stone",count:1},Tags:["corpse_drop"],PickupDelay:10s}
execute in pubb:arena run execute if data entity @s Inventory[{Slot:23b}] run data modify entity @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] Item set from storage pubb:drop v
execute in pubb:arena run execute if data entity @s Inventory[{Slot:23b}] run tag @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] remove corpse_drop
execute if data entity @s Inventory[{Slot:24b}] run data modify storage pubb:drop v set from entity @s Inventory[{Slot:24b}]
execute if data entity @s Inventory[{Slot:24b}] run data remove storage pubb:drop v.Slot
execute in pubb:arena run execute if data entity @s Inventory[{Slot:24b}] run summon minecraft:item ~ ~1 ~ {Item:{id:"minecraft:stone",count:1},Tags:["corpse_drop"],PickupDelay:10s}
execute in pubb:arena run execute if data entity @s Inventory[{Slot:24b}] run data modify entity @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] Item set from storage pubb:drop v
execute in pubb:arena run execute if data entity @s Inventory[{Slot:24b}] run tag @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] remove corpse_drop
execute if data entity @s Inventory[{Slot:25b}] run data modify storage pubb:drop v set from entity @s Inventory[{Slot:25b}]
execute if data entity @s Inventory[{Slot:25b}] run data remove storage pubb:drop v.Slot
execute in pubb:arena run execute if data entity @s Inventory[{Slot:25b}] run summon minecraft:item ~ ~1 ~ {Item:{id:"minecraft:stone",count:1},Tags:["corpse_drop"],PickupDelay:10s}
execute in pubb:arena run execute if data entity @s Inventory[{Slot:25b}] run data modify entity @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] Item set from storage pubb:drop v
execute in pubb:arena run execute if data entity @s Inventory[{Slot:25b}] run tag @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] remove corpse_drop
execute if data entity @s Inventory[{Slot:26b}] run data modify storage pubb:drop v set from entity @s Inventory[{Slot:26b}]
execute if data entity @s Inventory[{Slot:26b}] run data remove storage pubb:drop v.Slot
execute in pubb:arena run execute if data entity @s Inventory[{Slot:26b}] run summon minecraft:item ~ ~1 ~ {Item:{id:"minecraft:stone",count:1},Tags:["corpse_drop"],PickupDelay:10s}
execute in pubb:arena run execute if data entity @s Inventory[{Slot:26b}] run data modify entity @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] Item set from storage pubb:drop v
execute in pubb:arena run execute if data entity @s Inventory[{Slot:26b}] run tag @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] remove corpse_drop
execute if data entity @s Inventory[{Slot:27b}] run data modify storage pubb:drop v set from entity @s Inventory[{Slot:27b}]
execute if data entity @s Inventory[{Slot:27b}] run data remove storage pubb:drop v.Slot
execute in pubb:arena run execute if data entity @s Inventory[{Slot:27b}] run summon minecraft:item ~ ~1 ~ {Item:{id:"minecraft:stone",count:1},Tags:["corpse_drop"],PickupDelay:10s}
execute in pubb:arena run execute if data entity @s Inventory[{Slot:27b}] run data modify entity @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] Item set from storage pubb:drop v
execute in pubb:arena run execute if data entity @s Inventory[{Slot:27b}] run tag @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] remove corpse_drop
execute if data entity @s Inventory[{Slot:28b}] run data modify storage pubb:drop v set from entity @s Inventory[{Slot:28b}]
execute if data entity @s Inventory[{Slot:28b}] run data remove storage pubb:drop v.Slot
execute in pubb:arena run execute if data entity @s Inventory[{Slot:28b}] run summon minecraft:item ~ ~1 ~ {Item:{id:"minecraft:stone",count:1},Tags:["corpse_drop"],PickupDelay:10s}
execute in pubb:arena run execute if data entity @s Inventory[{Slot:28b}] run data modify entity @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] Item set from storage pubb:drop v
execute in pubb:arena run execute if data entity @s Inventory[{Slot:28b}] run tag @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] remove corpse_drop
execute if data entity @s Inventory[{Slot:29b}] run data modify storage pubb:drop v set from entity @s Inventory[{Slot:29b}]
execute if data entity @s Inventory[{Slot:29b}] run data remove storage pubb:drop v.Slot
execute in pubb:arena run execute if data entity @s Inventory[{Slot:29b}] run summon minecraft:item ~ ~1 ~ {Item:{id:"minecraft:stone",count:1},Tags:["corpse_drop"],PickupDelay:10s}
execute in pubb:arena run execute if data entity @s Inventory[{Slot:29b}] run data modify entity @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] Item set from storage pubb:drop v
execute in pubb:arena run execute if data entity @s Inventory[{Slot:29b}] run tag @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] remove corpse_drop
execute if data entity @s Inventory[{Slot:30b}] run data modify storage pubb:drop v set from entity @s Inventory[{Slot:30b}]
execute if data entity @s Inventory[{Slot:30b}] run data remove storage pubb:drop v.Slot
execute in pubb:arena run execute if data entity @s Inventory[{Slot:30b}] run summon minecraft:item ~ ~1 ~ {Item:{id:"minecraft:stone",count:1},Tags:["corpse_drop"],PickupDelay:10s}
execute in pubb:arena run execute if data entity @s Inventory[{Slot:30b}] run data modify entity @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] Item set from storage pubb:drop v
execute in pubb:arena run execute if data entity @s Inventory[{Slot:30b}] run tag @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] remove corpse_drop
execute if data entity @s Inventory[{Slot:31b}] run data modify storage pubb:drop v set from entity @s Inventory[{Slot:31b}]
execute if data entity @s Inventory[{Slot:31b}] run data remove storage pubb:drop v.Slot
execute in pubb:arena run execute if data entity @s Inventory[{Slot:31b}] run summon minecraft:item ~ ~1 ~ {Item:{id:"minecraft:stone",count:1},Tags:["corpse_drop"],PickupDelay:10s}
execute in pubb:arena run execute if data entity @s Inventory[{Slot:31b}] run data modify entity @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] Item set from storage pubb:drop v
execute in pubb:arena run execute if data entity @s Inventory[{Slot:31b}] run tag @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] remove corpse_drop
execute if data entity @s Inventory[{Slot:32b}] run data modify storage pubb:drop v set from entity @s Inventory[{Slot:32b}]
execute if data entity @s Inventory[{Slot:32b}] run data remove storage pubb:drop v.Slot
execute in pubb:arena run execute if data entity @s Inventory[{Slot:32b}] run summon minecraft:item ~ ~1 ~ {Item:{id:"minecraft:stone",count:1},Tags:["corpse_drop"],PickupDelay:10s}
execute in pubb:arena run execute if data entity @s Inventory[{Slot:32b}] run data modify entity @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] Item set from storage pubb:drop v
execute in pubb:arena run execute if data entity @s Inventory[{Slot:32b}] run tag @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] remove corpse_drop
execute if data entity @s Inventory[{Slot:33b}] run data modify storage pubb:drop v set from entity @s Inventory[{Slot:33b}]
execute if data entity @s Inventory[{Slot:33b}] run data remove storage pubb:drop v.Slot
execute in pubb:arena run execute if data entity @s Inventory[{Slot:33b}] run summon minecraft:item ~ ~1 ~ {Item:{id:"minecraft:stone",count:1},Tags:["corpse_drop"],PickupDelay:10s}
execute in pubb:arena run execute if data entity @s Inventory[{Slot:33b}] run data modify entity @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] Item set from storage pubb:drop v
execute in pubb:arena run execute if data entity @s Inventory[{Slot:33b}] run tag @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] remove corpse_drop
execute if data entity @s Inventory[{Slot:34b}] run data modify storage pubb:drop v set from entity @s Inventory[{Slot:34b}]
execute if data entity @s Inventory[{Slot:34b}] run data remove storage pubb:drop v.Slot
execute in pubb:arena run execute if data entity @s Inventory[{Slot:34b}] run summon minecraft:item ~ ~1 ~ {Item:{id:"minecraft:stone",count:1},Tags:["corpse_drop"],PickupDelay:10s}
execute in pubb:arena run execute if data entity @s Inventory[{Slot:34b}] run data modify entity @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] Item set from storage pubb:drop v
execute in pubb:arena run execute if data entity @s Inventory[{Slot:34b}] run tag @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] remove corpse_drop
execute if data entity @s Inventory[{Slot:35b}] run data modify storage pubb:drop v set from entity @s Inventory[{Slot:35b}]
execute if data entity @s Inventory[{Slot:35b}] run data remove storage pubb:drop v.Slot
execute in pubb:arena run execute if data entity @s Inventory[{Slot:35b}] run summon minecraft:item ~ ~1 ~ {Item:{id:"minecraft:stone",count:1},Tags:["corpse_drop"],PickupDelay:10s}
execute in pubb:arena run execute if data entity @s Inventory[{Slot:35b}] run data modify entity @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] Item set from storage pubb:drop v
execute in pubb:arena run execute if data entity @s Inventory[{Slot:35b}] run tag @e[type=item,tag=corpse_drop,limit=1,sort=nearest,distance=0..] remove corpse_drop
