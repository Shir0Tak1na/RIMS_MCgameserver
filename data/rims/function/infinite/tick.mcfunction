# 防止成就卡在“已获得”状态导致之后不再触发（奖励函数没跑到/被跳过时会这样）
advancement revoke @s only rims:infinite/ladder
advancement revoke @s only rims:infinite/web
advancement revoke @s only rims:infinite/block
# 无限系列恢复逻辑（每个玩家每 tick 跑一次）
# inf_last：1=熔岩主手 2=水主手 4=熔岩副手 5=水副手 7=梯子请求 8=蜘蛛网请求 17/18=延迟一 tick 的补回

# 水/熔岩：出现空桶就换回
execute if score @s inf_last matches 1 if items entity @s weapon.mainhand minecraft:bucket run loot replace entity @s weapon.mainhand loot opencase:artifact/infinite/lava
execute if score @s inf_last matches 2 if items entity @s weapon.mainhand minecraft:bucket run loot replace entity @s weapon.mainhand loot opencase:artifact/infinite/water
execute if score @s inf_last matches 4 if items entity @s weapon.offhand minecraft:bucket run loot replace entity @s weapon.offhand loot opencase:artifact/infinite/lava
execute if score @s inf_last matches 5 if items entity @s weapon.offhand minecraft:bucket run loot replace entity @s weapon.offhand loot opencase:artifact/infinite/water

# 牛奶桶：分两拍，避免同 tick 客户端同步（先换回上一 tick 标记的 10，再标记本 tick 的 9）
execute if score @s inf_last matches 10 if items entity @s weapon.mainhand minecraft:bucket run loot replace entity @s weapon.mainhand loot opencase:artifact/infinite/milk
execute if score @s inf_last matches 10 if items entity @s weapon.mainhand minecraft:bucket run scoreboard players set @s inf_last 0
execute if score @s inf_last matches 10 run scoreboard players set @s inf_last 0
execute if score @s inf_last matches 9 if items entity @s weapon.mainhand minecraft:bucket run scoreboard players set @s inf_last 10
execute if score @s inf_last matches 9 run scoreboard players set @s inf_last 0

# 风弹 / 船：消耗后延迟一拍补回（先主手，主手有东西才补副手，两手都满给背包）
execute if score @s inf_last matches 21 run scoreboard players set #inf_done rims_game 0
execute if score @s inf_last matches 21 unless items entity @s weapon.mainhand * run scoreboard players set #inf_done rims_game 1
execute if score @s inf_last matches 21 unless items entity @s weapon.mainhand * run function rims:infinite/wind_main
execute if score @s inf_last matches 21 if score #inf_done rims_game matches 0 unless items entity @s weapon.offhand * run function rims:infinite/wind_off
execute if score @s inf_last matches 21 if score #inf_done rims_game matches 0 if items entity @s weapon.offhand * run function rims:infinite/wind_give
execute if score @s inf_last matches 21 run scoreboard players set @s inf_last 0
execute if score @s inf_last matches 23 run scoreboard players set #inf_done rims_game 0
execute if score @s inf_last matches 23 unless items entity @s weapon.mainhand * run scoreboard players set #inf_done rims_game 1
execute if score @s inf_last matches 23 unless items entity @s weapon.mainhand * run function rims:infinite/boat_main
execute if score @s inf_last matches 23 if score #inf_done rims_game matches 0 unless items entity @s weapon.offhand * run function rims:infinite/boat_off
execute if score @s inf_last matches 23 if score #inf_done rims_game matches 0 if items entity @s weapon.offhand * run function rims:infinite/boat_give
execute if score @s inf_last matches 23 run scoreboard players set @s inf_last 0
execute if score @s inf_last matches 20 run scoreboard players set @s inf_last 21
execute if score @s inf_last matches 22 run scoreboard players set @s inf_last 23

# 细雪：分两拍处理，避免和放置消耗抢同一 tick 的客户端同步
# 上一 tick 标记为 2 的，现在换回
execute if score @s inf_snow matches 2 if items entity @s weapon.mainhand minecraft:bucket run loot replace entity @s weapon.mainhand loot opencase:artifact/infinite/snow
execute if score @s inf_snow matches 2 if items entity @s weapon.mainhand minecraft:bucket run scoreboard players set @s inf_snow 0
execute if score @s inf_snow matches 2 if items entity @s weapon.offhand minecraft:bucket run loot replace entity @s weapon.offhand loot opencase:artifact/infinite/snow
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
execute if score @s inf_last matches 31 run scoreboard players set #inf_done rims_game 0
execute if score @s inf_last matches 31 unless items entity @s weapon.mainhand * run scoreboard players set #inf_done rims_game 1
execute if score @s inf_last matches 31 if score #inf_done rims_game matches 1 run function rims:infinite/block_restore_main
execute if score @s inf_last matches 31 if score #inf_done rims_game matches 0 unless items entity @s weapon.offhand * run function rims:infinite/block_restore_off
execute if score @s inf_last matches 31 if score #inf_done rims_game matches 0 if items entity @s weapon.offhand * run function rims:infinite/block_give
execute if score @s inf_last matches 31 run scoreboard players set @s inf_last 0
execute if score @s inf_last matches 30 run scoreboard players set @s inf_last 31

# 梯子/蜘蛛网：排队一 tick 后补回；先补主手，主手有东西才补副手，两只手都有就塞背包（避免一次补两把）
execute if score @s inf_last matches 17 run scoreboard players set #inf_main rims_game 0
execute if score @s inf_last matches 17 unless items entity @s weapon.mainhand * run scoreboard players set #inf_main rims_game 1
execute if score @s inf_last matches 17 if score #inf_main rims_game matches 1 run loot replace entity @s weapon.mainhand loot opencase:artifact/infinite/ladder
execute if score @s inf_last matches 17 if score #inf_main rims_game matches 0 unless items entity @s weapon.offhand * run loot replace entity @s weapon.offhand loot opencase:artifact/infinite/ladder
execute if score @s inf_last matches 17 if score #inf_main rims_game matches 0 if items entity @s weapon.offhand * run loot give @s loot opencase:artifact/infinite/ladder
execute if score @s inf_last matches 18 run scoreboard players set #inf_main rims_game 0
execute if score @s inf_last matches 18 unless items entity @s weapon.mainhand * run scoreboard players set #inf_main rims_game 1
execute if score @s inf_last matches 18 if score #inf_main rims_game matches 1 run loot replace entity @s weapon.mainhand loot opencase:artifact/infinite/web
execute if score @s inf_last matches 18 if score #inf_main rims_game matches 0 unless items entity @s weapon.offhand * run loot replace entity @s weapon.offhand loot opencase:artifact/infinite/web
execute if score @s inf_last matches 18 if score #inf_main rims_game matches 0 if items entity @s weapon.offhand * run loot give @s loot opencase:artifact/infinite/web
execute if score @s inf_last matches 17..18 run scoreboard players set @s inf_last 0
execute if score @s inf_last matches 7 run scoreboard players set @s inf_last 17
execute if score @s inf_last matches 8 run scoreboard players set @s inf_last 18

# 桶类记录用完即清
execute if score @s inf_last matches 1..6 run scoreboard players set @s inf_last 0
