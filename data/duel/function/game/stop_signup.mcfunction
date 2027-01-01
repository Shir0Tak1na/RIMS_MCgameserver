# 管理员取消 Duel 报名阶段：只清 Duel 状态与旧版残留标记；统一报名候场名单保留（可预报名/复用），释放区块并按归属释放 rims:plan
tag @a[tag=duel_pending] remove duel_pending
function duel:arena/wipe_cancel
scoreboard players set #signup duel_tmp 0
scoreboard players set #state duel_state 0
scoreboard players set #abort_silent rims_signup 0
execute in duel:arena run function duel:arena/release_chunks
execute if score plan_game rims_plan matches 7 if score plan_phase rims_plan matches 1..5 run function rims:plan/release
tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"text":"管理员已取消本次单挑报名。","color":"red"}]
