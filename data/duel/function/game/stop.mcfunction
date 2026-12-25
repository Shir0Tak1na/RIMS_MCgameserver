# 管理员中止：报名阶段(1)取消计划；对局阶段(2..4)送回全员并清理场地。
execute if score #state duel_state matches 1 run function duel:game/stop_signup
execute if score #state duel_state matches 1 run return 0
# 兜底：若 #state=0 但 Duel 仍占用 rims:plan 活跃槽位，仅在归属 Duel 时释放
execute if score #state duel_state matches 0 if score plan_game rims_plan matches 6 if score plan_phase rims_plan matches 1..5 run tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"text":"已清理残留的单挑开场计划槽。","color":"yellow"}]
execute if score #state duel_state matches 0 if score plan_game rims_plan matches 6 if score plan_phase rims_plan matches 1..5 in duel:arena run function duel:arena/release_chunks
execute if score #state duel_state matches 0 if score plan_game rims_plan matches 6 if score plan_phase rims_plan matches 1..5 run function rims:plan/release
execute if score #state duel_state matches 0 if score plan_game rims_plan matches 6 if score plan_phase rims_plan matches 0 run return 0
execute if score #state duel_state matches 0 run tellraw @a {"text":"[Duel] 当前没有进行中的单挑。","color":"gray"}
execute if score #state duel_state matches 0 run return 0
tellraw @a [{"text":"[Duel] ","color":"gold","bold":true},{"text":"本场单挑已被管理员中止。","color":"red"}]
function duel:game/cleanup
