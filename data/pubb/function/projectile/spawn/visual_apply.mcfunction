execute as @e[type=minecraft:item_display,tag=rims_proj_new] if score @s rx_type matches 1 run data modify entity @s item set value {id:"minecraft:prismarine_shard",count:1}
execute as @e[type=minecraft:item_display,tag=rims_proj_new] if score @s rx_type matches 2 run data modify entity @s item set value {id:"minecraft:blaze_powder",count:1}
execute as @e[type=minecraft:item_display,tag=rims_proj_new] if score @s rx_type matches 3 run data modify entity @s item set value {id:"minecraft:nether_star",count:1}
execute as @e[type=minecraft:item_display,tag=rims_proj_new] if score @s rx_type matches 4 run data modify entity @s item set value {id:"minecraft:cobweb",count:1}
execute as @e[type=minecraft:item_display,tag=rims_proj_new] if score @s rx_type matches 5 run data modify entity @s item set value {id:"minecraft:orange_dye",count:1}
execute as @e[type=minecraft:item_display,tag=rims_proj_new] if score @s rx_type matches 6 run data modify entity @s item set value {id:"minecraft:amethyst_shard",count:1}
execute as @e[type=minecraft:item_display,tag=rims_proj_new] if score @s rx_type matches 7 run data modify entity @s item set value {id:"minecraft:snowball",count:1}
execute as @e[type=minecraft:item_display,tag=rims_proj_new] run data modify entity @s transformation.scale set value [1.35f,1.35f,1.35f]
