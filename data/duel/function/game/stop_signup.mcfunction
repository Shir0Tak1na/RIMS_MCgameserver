# 取消报名阶段：清报名名单、释放区块并按归属释放 rims:plan
tag @a[tag=duel_pending] remove duel_pending
function duel:arena/wipe_cancel
scoreboard players set #signup duel_tmp 0
scoreboard players set #state duel_state 0
execute in duel:arena run function duel:arena/release_chunks
execute if score plan_game rims_plan matches 6 if score plan_phase rims_plan matches 1..5 run function rims:plan/release
tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"text":"管理员已取消本次单挑报名。","color":"red"}]
