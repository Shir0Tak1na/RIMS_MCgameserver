# 初始化世界与边界，然后自动开始第一阶段
# 参赛者 = 生存 / 冒险；创造 / 旁观 = 观众：不转生存、不登记、不清包、不发装备、不计数
# 上一局被淘汰的人放回生存（stop 里已经做过，这里兜底）
# 参赛候选：报名模式由入场钩子只给报名成功者，直开/旧调试路径全体生存冒险（roster/all）
execute unless entity @a[tag=pubb_roster] run function pubb:roster/all
execute in pubb:arena run gamemode survival @a[tag=pubb_roster,tag=eliminated]
execute in pubb:arena run gamemode survival @a[tag=pubb_roster,gamemode=adventure]
function pubb:gamerule/acquire
function pubb:hud/acquire
# 先把参赛名单定下来：下面所有「清包 / 发装备 / 加血量」都只对这份名单生效
tag @a remove alive
execute in pubb:arena run tag @a[tag=pubb_roster,gamemode=survival] add alive
tag @a[tag=alive] add pubb_participant
# 从其他小游戏（尤其是天坑）被拉进 PUBB 的参赛者：先按天坑正常离场规则退出天坑、回主世界等待区，再清包/发装备/空投
# 这里已确定 alive 名单，且退出天坑不会改动 pubb_roster/alive；随后 drop/launch 或地面模式会把 alive 送进 pubb:arena
execute as @a[tag=alive,tag=pit_player] run function rims:transfer/leave_pit
# 开局再次兜底：清掉地图区域内残留的掉落物/船/矿车/生物等
function pubb:reset/entities
# 开局清空参赛者背包（主背包 + 装备 + 副手）；末影箱和鞘翅也单独清，避免夹带
execute in pubb:arena run clear @a[tag=alive]
execute in pubb:arena run clear @a[tag=alive] minecraft:elytra
execute in pubb:arena run execute as @a[tag=alive] run data modify entity @s EnderItems set value []
# 跨局隔离：重置诸葛连弩弹匣，并确保两个弩的 shot 成就可以再次触发
execute in pubb:arena run advancement revoke @a[tag=alive] only pubb:player/shot_firework_crossbow
execute in pubb:arena run advancement revoke @a[tag=alive] only pubb:player/shot_repeater_crossbow
execute in pubb:arena run advancement revoke @a[tag=alive] only pubb:player/use_tracker
execute in pubb:arena run scoreboard players set @a[tag=alive] rims_ammo 32
execute in pubb:arena run effect clear @a[tag=alive]
execute in pubb:arena run xp set @a[tag=alive] 0 levels
# 不空投时在这里发基础补给；空投模式会在起飞前最后一次清空后由 drop/launch 发
execute unless score cfg_drop rims_cfg matches 1 run function pubb:game/kit
# 附魔要等级：给 30 级初始经验，配合青金石和 32 书架当场改装备
execute in pubb:arena run xp add @a[tag=alive] 30 levels
# 本局最大生命 50（25 颗心），并回满
execute in pubb:arena run execute as @a[tag=alive] run attribute @s minecraft:max_health base set 50
execute in pubb:arena run effect give @a[tag=alive] minecraft:instant_health 1 20 true
execute in pubb:arena run scoreboard players reset @a[tag=alive] rims_hp_last
execute in pubb:arena run scoreboard players set @a[tag=alive] rims_stats 0
execute in pubb:arena run execute as @a[tag=alive] run attribute @s minecraft:scale modifier remove rims:mushroom_scale
execute in pubb:arena run scoreboard players set @a[tag=alive] mushroom_expire 0
scoreboard players set #time rims_buff 0
execute in pubb:arena run advancement revoke @a[tag=alive] only pubb:player/use_wanted
execute in pubb:arena run advancement revoke @a[tag=alive] only pubb:player/use_grow_mushroom
execute in pubb:arena run advancement revoke @a[tag=alive] only pubb:player/use_shrink_mushroom
execute in pubb:arena run advancement revoke @a[tag=alive] only pubb:player/mushroom_hurt_player
execute in pubb:arena run advancement revoke @a[tag=alive] only pubb:player/mushroom_attack
# 把世界出生点挪到地图中心上空（原版出生点 240,64,432 在场地外，死了原地复活会掉到图外）
setworldspawn -361 92 -307
# 不再在开局统一重设全员重生点：重生走世界出生点 / 上一局结算时已复位过的个人重生点

tag @a remove eliminated
# 对局尚未开始：胜负判定必须等到第一阶段
scoreboard players set #match_live rims_game 0
scoreboard players set alive rims_game 0
execute in pubb:arena run execute as @a[tag=alive] run scoreboard players add alive rims_game 1
# 本局开局人数（用于判断是不是单人测试）
scoreboard players set #match_players rims_game 0
execute in pubb:arena run execute as @a[tag=alive] run scoreboard players add #match_players rims_game 1
execute in pubb:arena run scoreboard players set @a[tag=alive] rims_death 0
execute in pubb:arena run scoreboard players set @a[tag=alive] rims_death_last 0
# 一个人都没参赛（全员创造/旁观）：别让管理员对着一局空场发呆
execute if score #match_players rims_game matches 0 run tellraw @a {"text":"[Game] 没有参赛者：创造 / 旁观按观众处理，不参赛；请让玩家切到生存模式再开局。","color":"red"}
function pubb:zone/setup
# 开局就把地面物资撒好（数量/权重在 pubb:loot/spawn 里改）
function pubb:loot/spawn
# 观众（创造 / 旁观）不参赛：只提示，不改状态
execute in pubb:arena run execute as @a[gamemode=creative] run tellraw @s {"text":"[Game] 你在创造模式，本局按观众处理：不参赛、不计数、不进空投。切回生存即可参赛（下一局）。","color":"gray"}
execute in pubb:arena run execute as @a[gamemode=spectator] run tellraw @s {"text":"[Game] 你在旁观模式，本局按观众处理：不参赛、不计数、不进空投。","color":"gray"}
# 空投进场：只给参赛者发鞘翅，3 秒后从高空随机丢进地图；
# 全部落地后由 pubb:drop/end 自动开第一阶段，所以这里不再直接 schedule zphase1。
# 想跳过空投、直接在地面开打：/scoreboard players set drop_enabled rims_drop 0
# 除非显式关掉（cfg_drop = 0），否则一律走空投
execute if score cfg_drop rims_cfg matches 1 run function pubb:drop/start
# 不开空投时退化成地面撒点（地图 x/z 都是 -120..119，中心 -1）
# 不开空投时，就在这一步把人从主世界送进场地维度，再撒点
execute if score cfg_drop rims_cfg matches 0 run execute in minecraft:overworld as @a[tag=alive] run execute in pubb:arena run tp @s 0.5 120 0.5
execute if score cfg_drop rims_cfg matches 0 run execute in pubb:arena run spreadplayers -1 -1 10 110 false @a[tag=alive]
execute if score cfg_drop rims_cfg matches 0 run scoreboard players set state rims_game 4
# 不空投模式没有空投阶段：清掉可能残留的饱和
execute in pubb:arena run execute if score cfg_drop rims_cfg matches 0 run effect clear @a[tag=alive] minecraft:saturation
execute if score cfg_drop rims_cfg matches 0 run schedule function pubb:zone/phase_pre 1t
tellraw @a {"text":"游戏开始！第一阶段结束后开始第一次缩圈。","color":"green","bold":true}
# cue 2：游戏开始（仅地面撒点模式；空投模式在 drop/launch 里放，避开换维度清音）
execute if score cfg_drop rims_cfg matches 0 run function rims:music/pubg_start
