# 每 tick 按真实背包重算持有者 tag：掉落 / 被捡起 / 死亡都会换人，不能只在 give 时写 tag
tag @a[tag=swon_hot_carrier] remove swon_hot_carrier
execute as @a[tag=swon_alive] if items entity @s container.* minecraft:nether_star[minecraft:custom_data~{swon_hot_potato:1b}] run tag @s add swon_hot_carrier
execute as @a[tag=swon_alive,tag=swon_hot_carrier] run effect give @s minecraft:speed 2 0 true
