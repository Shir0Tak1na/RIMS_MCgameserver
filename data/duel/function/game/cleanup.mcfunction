# 终局/中止统一清理：送回所有选手与观战者、恢复 gamerule、清理 Kit/地图/方块/水岩浆/实体、释放区块票据与计划槽。
scoreboard players set #state duel_state 0
scoreboard players set #signup duel_tmp 0
scoreboard players set #countdown duel_tmp 0
scoreboard players set #elapsed duel_tmp 0
gamerule keep_inventory false
execute as @a[tag=duel_fighter] run function duel:game/release_fighter
execute as @a[tag=duel_spec] run function duel:game/release_spec
tag @a[tag=duel_pending] remove duel_pending
function #duel:kit/cleanup
execute in duel:arena run function #duel:map/cleanup
# 清掉 BuildUHC 残留的方块、水、岩浆、黑曜石与箭矢掉落物
execute in duel:arena run function duel:arena/wipe
execute in duel:arena run function duel:arena/release_chunks
execute if score plan_game rims_plan matches 6 if score plan_phase rims_plan matches 1..5 run function rims:plan/release
