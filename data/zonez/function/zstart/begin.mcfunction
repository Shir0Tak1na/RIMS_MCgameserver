# 初始化世界与边界，然后自动开始第一阶段
# 上一局被淘汰的人放回生存；开局统一把非旁观者切成生存
# 开局所有人一律回到生存：包括上次中止时可能残留的旁观者
gamemode survival @a
gamerule keep_inventory true
# 开局再次兜底：清掉地图区域内残留的掉落物/船/矿车/生物等
function rims:reset/entities
tellraw @a {"text":"[dbg] begin 开始","color":"dark_gray"}
# 开局清空背包（主背包 + 装备 + 副手）；末影箱和鞘翅也单独清，避免夹带
clear @a
clear @a minecraft:elytra
execute as @a run data modify entity @s EnderItems set value []
# 跨局隔离：重置诸葛连弩弹匣，并确保两个弩的 shot 成就可以再次触发
advancement revoke @a only rims:player/shot_firework_crossbow
advancement revoke @a only rims:player/shot_repeater_crossbow
advancement revoke @a only rims:player/use_tracker
scoreboard players set @a rims_ammo 32
effect clear @a
xp set @a 0 levels
# 不空投时在这里发基础补给；空投模式会在起飞前最后一次清空后由 drop/launch 发
execute unless score cfg_drop rims_cfg matches 1 run function rims:game/kit
# 附魔要等级：给 30 级初始经验，配合青金石和 32 书架当场改装备
xp add @a 30 levels
# 本局最大生命 50（25 颗心），并回满
execute as @a run attribute @s minecraft:max_health base set 50
effect give @a minecraft:instant_health 1 20 true
scoreboard players reset @a rims_hp_last
scoreboard players set @a rims_stats 0
execute as @a run attribute @s minecraft:scale modifier remove rims:mushroom_scale
scoreboard players set @a mushroom_expire 0
scoreboard players set #time rims_buff 0
advancement revoke @a only rims:player/use_wanted
advancement revoke @a only rims:player/use_grow_mushroom
advancement revoke @a only rims:player/use_shrink_mushroom
advancement revoke @a only rims:player/mushroom_hurt_player
advancement revoke @a only rims:player/mushroom_attack
# 把世界出生点挪到地图中心上空（原版出生点 240,64,432 在场地外，死了原地复活会掉到图外）
setworldspawn -120 150 -120
# 不再在开局统一重设全员重生点：重生走世界出生点 / 上一局结算时已复位过的个人重生点

tag @a remove eliminated
tag @a[gamemode=!spectator] add alive
# 对局尚未开始：胜负判定必须等到第一阶段
scoreboard players set #match_live rims_game 0
scoreboard players set alive rims_game 0
execute as @a[tag=alive] run scoreboard players add alive rims_game 1
# 本局开局人数（用于判断是不是单人测试）
scoreboard players set #match_players rims_game 0
execute as @a[tag=alive] run scoreboard players add #match_players rims_game 1
scoreboard players set @a rims_death 0
scoreboard players set @a rims_death_last 0
tellraw @a {"text":"[dbg] zsetup 即将执行","color":"dark_gray"}
function zonez:zsetup
# 开局就把地面物资撒好（数量/权重在 opencase:loot/spawn 里改）
tellraw @a {"text":"[dbg] zsetup 已返回，开始撒物资","color":"dark_gray"}
function opencase:loot/spawn
# 空投进场：全员发鞘翅，3 秒后从高空随机丢进地图；
# 全部落地后由 rims:drop/end 自动开第一阶段，所以这里不再直接 schedule zphase1。
# 想跳过空投、直接在地面开打：/scoreboard players set drop_enabled rims_drop 0
# 除非显式关掉（cfg_drop = 0），否则一律走空投
execute unless score cfg_drop rims_cfg matches 0 run tellraw @a {"text":"[dbg] 物资已撒，开始空投","color":"dark_gray"}
execute if score cfg_drop rims_cfg matches 1 run function rims:drop/start
# 不开空投时退化成地面撒点（地图 x/z 都是 -239..0，中心 -120）
execute if score cfg_drop rims_cfg matches 0 run spreadplayers -120 -120 10 110 false @a
execute if score cfg_drop rims_cfg matches 0 run scoreboard players set state rims_game 4
# 不空投模式没有空投阶段：清掉可能残留的饱和
execute if score cfg_drop rims_cfg matches 0 run effect clear @a[gamemode=!spectator] minecraft:saturation
execute if score cfg_drop rims_cfg matches 0 run schedule function zonez:zphasepre 1t
tellraw @a {"text":"游戏开始！第一阶段结束后开始第一次缩圈。","color":"green","bold":true}
