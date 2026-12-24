# 每 tick 按真实背包重算持有者 tag：掉落 / 被捡起 / 换副手 / 拖到鼠标或合成格 / 死亡都会同步更新
tag @a[tag=swon_hot_carrier] remove swon_hot_carrier
execute as @a[tag=swon_alive] if items entity @s container.* minecraft:nether_star[minecraft:custom_data~{swon_hot_potato:1b}] run tag @s add swon_hot_carrier
execute as @a[tag=swon_alive] if items entity @s weapon.offhand minecraft:nether_star[minecraft:custom_data~{swon_hot_potato:1b}] run tag @s add swon_hot_carrier
execute as @a[tag=swon_alive] if items entity @s player.cursor minecraft:nether_star[minecraft:custom_data~{swon_hot_potato:1b}] run tag @s add swon_hot_carrier
execute as @a[tag=swon_alive] if items entity @s player.crafting.* minecraft:nether_star[minecraft:custom_data~{swon_hot_potato:1b}] run tag @s add swon_hot_carrier
execute as @a[tag=swon_alive,tag=swon_hot_carrier] run effect give @s minecraft:speed 2 0 true
