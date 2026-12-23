# 防止成就卡在“已获得”状态导致之后不再触发（奖励函数没跑到/被跳过时会这样）
advancement revoke @s only pubb:infinite/ladder
advancement revoke @s only pubb:infinite/web
advancement revoke @s only pubb:infinite/block
# 无限系列恢复逻辑（每个玩家每 tick 跑一次）
# 每类无限物品使用自己的 inf_* 待补回状态；使用另一种无限物品不会覆盖还在排队的补回（船/风弹/方块等不再共用 inf_last）

# 水/熔岩：出现空桶就换回
execute if score @s inf_bucket matches 1 if items entity @s weapon.mainhand minecraft:bucket run loot replace entity @s weapon.mainhand loot pubb:artifact/infinite/lava
execute if score @s inf_bucket matches 2 if items entity @s weapon.mainhand minecraft:bucket run loot replace entity @s weapon.mainhand loot pubb:artifact/infinite/water
execute if score @s inf_bucket matches 4 if items entity @s weapon.offhand minecraft:bucket run loot replace entity @s weapon.offhand loot pubb:artifact/infinite/lava
execute if score @s inf_bucket matches 5 if items entity @s weapon.offhand minecraft:bucket run loot replace entity @s weapon.offhand loot pubb:artifact/infinite/water

# 牛奶桶：分两拍，避免同 tick 客户端同步（先换回上一 tick 标记的 10，再标记本 tick 的 9）
execute if score @s inf_milk matches 10 if items entity @s weapon.mainhand minecraft:bucket run loot replace entity @s weapon.mainhand loot pubb:artifact/infinite/milk
execute if score @s inf_milk matches 10 if items entity @s weapon.mainhand minecraft:bucket run scoreboard players set @s inf_milk 0
execute if score @s inf_milk matches 10 run scoreboard players set @s inf_milk 0
execute if score @s inf_milk matches 9 if items entity @s weapon.mainhand minecraft:bucket run scoreboard players set @s inf_milk 10
execute if score @s inf_milk matches 9 run scoreboard players set @s inf_milk 0

# 风弹 / 船：各自独立的待补回状态（延迟一拍；先主手，主手有东西才补副手，两手都满给背包）
execute if score @s inf_wind matches 21 run scoreboard players set #inf_done rims_game 0
execute if score @s inf_wind matches 21 unless items entity @s weapon.mainhand * run scoreboard players set #inf_done rims_game 1
execute if score @s inf_wind matches 21 unless items entity @s weapon.mainhand * run function pubb:infinite/wind_main
execute if score @s inf_wind matches 21 if score #inf_done rims_game matches 0 if items entity @s weapon.offhand * run function pubb:infinite/wind_give
execute if score @s inf_wind matches 21 if score #inf_done rims_game matches 0 unless items entity @s weapon.offhand * run function pubb:infinite/wind_off
execute if score @s inf_wind matches 21 run scoreboard players set @s inf_wind 0
execute if score @s inf_boat matches 23 run scoreboard players set #inf_done rims_game 0
execute if score @s inf_boat matches 23 unless items entity @s weapon.mainhand * run scoreboard players set #inf_done rims_game 1
execute if score @s inf_boat matches 23 unless items entity @s weapon.mainhand * run function pubb:infinite/boat_main
execute if score @s inf_boat matches 23 if score #inf_done rims_game matches 0 if items entity @s weapon.offhand * run function pubb:infinite/boat_give
execute if score @s inf_boat matches 23 if score #inf_done rims_game matches 0 unless items entity @s weapon.offhand * run function pubb:infinite/boat_off
execute if score @s inf_boat matches 23 run scoreboard players set @s inf_boat 0
execute if score @s inf_wind matches 20 run scoreboard players set @s inf_wind 21
execute if score @s inf_boat matches 22 run scoreboard players set @s inf_boat 23

# 细雪：分两拍处理，避免和放置消耗抢同一 tick 的客户端同步
# 上一 tick 标记为 2 的，现在换回
execute if score @s inf_snow matches 2 if items entity @s weapon.mainhand minecraft:bucket run loot replace entity @s weapon.mainhand loot pubb:artifact/infinite/snow
execute if score @s inf_snow matches 2 if items entity @s weapon.mainhand minecraft:bucket run scoreboard players set @s inf_snow 0
execute if score @s inf_snow matches 2 if items entity @s weapon.offhand minecraft:bucket run loot replace entity @s weapon.offhand loot pubb:artifact/infinite/snow
execute if score @s inf_snow matches 2 if items entity @s weapon.offhand minecraft:bucket run scoreboard players set @s inf_snow 0
# 持有神器时记为 1
execute if items entity @s weapon.mainhand minecraft:powder_snow_bucket[minecraft:custom_data~{rims_infinite:"snow"}] run scoreboard players set @s inf_snow 1
execute if items entity @s weapon.offhand minecraft:powder_snow_bucket[minecraft:custom_data~{rims_infinite:"snow"}] run scoreboard players set @s inf_snow 1
# 手上出现空桶 → 标记 2，下一 tick 再换回
execute if score @s inf_snow matches 1 if items entity @s weapon.mainhand minecraft:bucket run scoreboard players set @s inf_snow 2
execute if score @s inf_snow matches 1 if items entity @s weapon.offhand minecraft:bucket run scoreboard players set @s inf_snow 2
# 既没有神器也没有空桶 → 清理
execute if score @s inf_snow matches 1..2 unless items entity @s weapon.mainhand minecraft:bucket unless items entity @s weapon.offhand minecraft:bucket unless items entity @s weapon.mainhand minecraft:powder_snow_bucket unless items entity @s weapon.offhand minecraft:powder_snow_bucket run scoreboard players set @s inf_snow 0

# 无限方块：记录手持神器编号，放置后延迟一拍补回（先主手，主手已有才补副手，两手都满塞背包）
execute if data entity @s SelectedItem.components."minecraft:custom_data".rims_code store result score @s inf_code run data get entity @s SelectedItem.components."minecraft:custom_data".rims_code
execute if data entity @s Inventory[{Slot:-106b}].components."minecraft:custom_data".rims_code store result score @s inf_code run data get entity @s Inventory[{Slot:-106b}].components."minecraft:custom_data".rims_code
execute if score @s inf_block matches 31 run scoreboard players set #inf_done rims_game 0
execute if score @s inf_block matches 31 unless items entity @s weapon.mainhand * run scoreboard players set #inf_done rims_game 1
execute if score @s inf_block matches 31 if score #inf_done rims_game matches 1 run function pubb:infinite/block_restore_main
execute if score @s inf_block matches 31 if score #inf_done rims_game matches 0 if items entity @s weapon.offhand * run function pubb:infinite/block_give
execute if score @s inf_block matches 31 if score #inf_done rims_game matches 0 unless items entity @s weapon.offhand * run function pubb:infinite/block_restore_off
execute if score @s inf_block matches 31 run scoreboard players set @s inf_block 0
execute if score @s inf_block matches 30 run scoreboard players set @s inf_block 31

# 梯子/蜘蛛网：各自独立排队一 tick 后补回；先补主手，主手有东西才补副手，两只手都有就塞背包（避免一次补两把）
execute if score @s inf_ladder matches 17 run scoreboard players set #inf_main rims_game 0
execute if score @s inf_ladder matches 17 unless items entity @s weapon.mainhand * run scoreboard players set #inf_main rims_game 1
execute if score @s inf_ladder matches 17 if score #inf_main rims_game matches 1 run loot replace entity @s weapon.mainhand loot pubb:artifact/infinite/ladder
execute if score @s inf_ladder matches 17 if score #inf_main rims_game matches 0 if items entity @s weapon.offhand * run loot give @s loot pubb:artifact/infinite/ladder
execute if score @s inf_ladder matches 17 if score #inf_main rims_game matches 0 unless items entity @s weapon.offhand * run loot replace entity @s weapon.offhand loot pubb:artifact/infinite/ladder
execute if score @s inf_web matches 18 run scoreboard players set #inf_main rims_game 0
execute if score @s inf_web matches 18 unless items entity @s weapon.mainhand * run scoreboard players set #inf_main rims_game 1
execute if score @s inf_web matches 18 if score #inf_main rims_game matches 1 run loot replace entity @s weapon.mainhand loot pubb:artifact/infinite/web
execute if score @s inf_web matches 18 if score #inf_main rims_game matches 0 if items entity @s weapon.offhand * run loot give @s loot pubb:artifact/infinite/web
execute if score @s inf_web matches 18 if score #inf_main rims_game matches 0 unless items entity @s weapon.offhand * run loot replace entity @s weapon.offhand loot pubb:artifact/infinite/web
execute if score @s inf_ladder matches 17 run scoreboard players set @s inf_ladder 0
execute if score @s inf_web matches 18 run scoreboard players set @s inf_web 0
execute if score @s inf_ladder matches 7 run scoreboard players set @s inf_ladder 17
execute if score @s inf_web matches 8 run scoreboard players set @s inf_web 18

# 桶类记录用完即清
execute if score @s inf_bucket matches 1..6 run scoreboard players set @s inf_bucket 0
