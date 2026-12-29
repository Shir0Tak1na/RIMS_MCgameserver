# Kit 5：Crossbow 定时升级与补给（1 分钟 / 3 分钟 / 5 分钟 / 7 分钟，后续不再刷新，10 分钟强制平局）
execute unless score #kit duel_tmp matches 5 run return 0
# 每 tick 跟踪双手连弩的实际装填弹种（手装首发与弹匣连发期间都检查，不能只在补给时检查）。
execute as @a[tag=duel_fighter] run function duel:kits/crossbow/track_manual

# 1 分钟（1200 tick）：石剑 → 锋利 II；刷新普通箭(3组)、珍珠(3)、筑墙砖(5)、金苹果(3)
execute if score #elapsed duel_tmp matches 1200 as @a[tag=duel_fighter] run clear @s minecraft:stone_sword
execute if score #elapsed duel_tmp matches 1200 as @a[tag=duel_fighter] run give @s minecraft:stone_sword[minecraft:unbreakable={},minecraft:enchantments={"minecraft:sharpness":2}]
execute if score #elapsed duel_tmp matches 1200 as @a[tag=duel_fighter] run clear @s minecraft:arrow
execute if score #elapsed duel_tmp matches 1200 as @a[tag=duel_fighter] run give @s minecraft:arrow 192
execute if score #elapsed duel_tmp matches 1200 as @a[tag=duel_fighter] run function duel:kits/crossbow/refresh_supplies
execute if score #elapsed duel_tmp matches 1200 run tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"text":"1 分钟补给：","color":"aqua","bold":true},{"text":"石剑升级为 ","color":"gray"},{"text":"锋利 II","color":"yellow","bold":true},{"text":"，普通箭 / 珍珠 / 筑墙砖 / 金苹果已刷新！","color":"green"}]
execute if score #elapsed duel_tmp matches 1200 as @a[tag=duel_fighter] at @s run playsound minecraft:entity.player.levelup player @s ~ ~ ~ 0.8 1.2

# 3 分钟（3600 tick）：石剑 → 锋利 III；刷新珍珠/筑墙砖/金苹果；发瞬间伤害 I 药箭
execute if score #elapsed duel_tmp matches 3600 as @a[tag=duel_fighter] run clear @s minecraft:stone_sword
execute if score #elapsed duel_tmp matches 3600 as @a[tag=duel_fighter] run give @s minecraft:stone_sword[minecraft:unbreakable={},minecraft:enchantments={"minecraft:sharpness":3}]
execute if score #elapsed duel_tmp matches 3600 as @a[tag=duel_fighter] run function duel:kits/crossbow/refresh_supplies
execute if score #elapsed duel_tmp matches 3600 as @a[tag=duel_fighter] run give @s minecraft:tipped_arrow[minecraft:potion_contents={potion:"minecraft:harming"}] 64
execute if score #elapsed duel_tmp matches 3600 run tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"text":"3 分钟补给：","color":"aqua","bold":true},{"text":"石剑升级为 ","color":"gray"},{"text":"锋利 III","color":"yellow","bold":true},{"text":"，珍珠 / 筑墙砖 / 金苹果已刷新，发放 ","color":"green"},{"text":"瞬间伤害 I 药箭","color":"light_purple","bold":true},{"text":"！","color":"green"},{"text":" 把目标药箭放到副手或背包靠前槽位，空弩手装上膛后即可整匣连发。","color":"gray"}]
execute if score #elapsed duel_tmp matches 3600 as @a[tag=duel_fighter] at @s run playsound minecraft:entity.player.levelup player @s ~ ~ ~ 0.8 1.2

# 5 分钟（6000 tick）：石剑 → 锋利 IV；刷新珍珠/筑墙砖/金苹果
execute if score #elapsed duel_tmp matches 6000 as @a[tag=duel_fighter] run clear @s minecraft:stone_sword
execute if score #elapsed duel_tmp matches 6000 as @a[tag=duel_fighter] run give @s minecraft:stone_sword[minecraft:unbreakable={},minecraft:enchantments={"minecraft:sharpness":4}]
execute if score #elapsed duel_tmp matches 6000 as @a[tag=duel_fighter] run function duel:kits/crossbow/refresh_supplies
execute if score #elapsed duel_tmp matches 6000 run tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"text":"5 分钟补给：","color":"aqua","bold":true},{"text":"石剑升级为 ","color":"gray"},{"text":"锋利 IV","color":"yellow","bold":true},{"text":"，珍珠 / 筑墙砖 / 金苹果已刷新！","color":"green"}]
execute if score #elapsed duel_tmp matches 6000 as @a[tag=duel_fighter] at @s run playsound minecraft:entity.player.levelup player @s ~ ~ ~ 0.8 1.2

# 7 分钟（8400 tick）：石剑 → 锋利 V；刷新珍珠/筑墙砖/金苹果；发瞬间伤害 II 药箭（后续不再刷新）
execute if score #elapsed duel_tmp matches 8400 as @a[tag=duel_fighter] run clear @s minecraft:stone_sword
execute if score #elapsed duel_tmp matches 8400 as @a[tag=duel_fighter] run give @s minecraft:stone_sword[minecraft:unbreakable={},minecraft:enchantments={"minecraft:sharpness":5}]
execute if score #elapsed duel_tmp matches 8400 as @a[tag=duel_fighter] run function duel:kits/crossbow/refresh_supplies
execute if score #elapsed duel_tmp matches 8400 as @a[tag=duel_fighter] run give @s minecraft:tipped_arrow[minecraft:potion_contents={potion:"minecraft:strong_harming"}] 64
execute if score #elapsed duel_tmp matches 8400 run tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"text":"7 分钟最终补给：","color":"red","bold":true},{"text":"石剑升级为 ","color":"gray"},{"text":"锋利 V","color":"yellow","bold":true},{"text":"，珍珠 / 筑墙砖 / 金苹果已刷新，发放 ","color":"green"},{"text":"瞬间伤害 II 药箭","color":"dark_purple","bold":true},{"text":"！（后续不再刷新，10 分钟强制平局）","color":"gray"},{"text":" 把目标药箭放到副手或背包靠前槽位，空弩手装上膛后即可整匣连发。","color":"gray"}]
execute if score #elapsed duel_tmp matches 8400 as @a[tag=duel_fighter] at @s run playsound minecraft:entity.player.levelup player @s ~ ~ ~ 0.8 1.4
