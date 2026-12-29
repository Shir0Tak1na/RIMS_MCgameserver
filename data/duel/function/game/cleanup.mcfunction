# 终局/中止统一清理：送回所有选手与观战者、恢复 gamerule、清理 Kit/地图/方块/水岩浆/实体、释放区块票据与计划槽。
scoreboard players set #state duel_state 0
scoreboard players set #signup duel_tmp 0
scoreboard players set #countdown duel_tmp 0
scoreboard players set #elapsed duel_tmp 0
function #duel:kit/cleanup
function duel:gamerule/release
function trace:cfg
execute as @a[tag=duel_fighter] run function duel:game/release_fighter
execute as @a[tag=duel_spec] run function duel:game/release_spec
# 迁移清理：旧版 Duel 私有报名标记（统一报名候场名单不在这里清，由各自的报名/占用时机管理）
tag @a[tag=duel_pending] remove duel_pending
execute in duel:arena run function #duel:map/cleanup
# 分 tick 清掉 6×6 区块内 BuildUHC 残留的方块、水、岩浆、黑曜石与箭矢，清完后自动释放区块
scoreboard players set #wipe_cb duel_tmp 2
function duel:arena/wipe_start
execute if score plan_game rims_plan matches 7 if score plan_phase rims_plan matches 1..5 run function rims:plan/release
