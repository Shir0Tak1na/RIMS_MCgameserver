# ============================================================
# 开一场开场计划（唯一入口）：调用前先把 req_* 写好
#   req_game      1=pubb 2=bridge 3=colorparty 4=swon 5=fbo 6=pit 7=duel
#   req_mode      1=大厅（有倒计时） 2=直开（跳过大厅）
#   req_parallel  1=倒计时与备场并行（PUBB / SWON） 0=备好再倒计时（战桥 / 派对）
#   req_ticks     倒计时总长（tick；0=不倒数，备好就入场）
#   req_hold_max  倒计时归零后等场地的上限（tick；0=无限等）
#   req_force     1=允许顶掉「自己这个玩法」正在跑的一局 / 大厅，别的玩法仍然拒绝
# ============================================================
# 1) 槽位：一次只跑一个计划
execute if score plan_phase rims_plan matches 1..5 unless score plan_game rims_plan = req_game rims_plan run tellraw @s [{"text":"[RIMS] 已有一场开场计划在进行（玩法 ","color":"red"},{"score":{"name":"plan_game","objective":"rims_plan"}},{"text":"）。先等它结束，或用占用中那个玩法的 stop 命令中止。","color":"red"}]
execute if score plan_phase rims_plan matches 1..5 unless score plan_game rims_plan = req_game rims_plan run return 0
execute if score plan_phase rims_plan matches 1..5 unless score req_force rims_plan matches 1 run tellraw @s {"text":"[RIMS] 本玩法已经有一场开场计划在进行。先等它结束，或用本玩法的 stop 命令中止。","color":"red"}
execute if score plan_phase rims_plan matches 1..5 unless score req_force rims_plan matches 1 run return 0
execute if score plan_phase rims_plan matches 1..5 run function rims:plan/free

# 2) 互斥：先判定再写入计划槽——被拒时不覆盖 plan_game，避免留下「玩法已写入但计划空闲」的残影
#    taken 只看 req_game / req_force 与各玩法状态，不依赖 plan_game
function rims:plan/taken
execute if score #busy rims_plan matches 1 run tellraw @s [{"text":"[RIMS] 已有对局或开场在进行（玩法 ","color":"red"},{"score":{"name":"#busy_id","objective":"rims_plan"}},{"text":"）。先结束它（用那个玩法的 stop 命令），再开这一局。","color":"red"}]
execute if score #busy rims_plan matches 1 run function rims:plan/free
execute if score #busy rims_plan matches 1 run return 0

# 3) 受理：把请求抄进计划槽
scoreboard players operation plan_game rims_plan = req_game rims_plan
scoreboard players operation plan_mode rims_plan = req_mode rims_plan
scoreboard players operation plan_parallel rims_plan = req_parallel rims_plan
scoreboard players operation plan_ticks rims_plan = req_ticks rims_plan
scoreboard players operation plan_hold_max rims_plan = req_hold_max rims_plan
scoreboard players set plan_phase rims_plan 1
scoreboard players set plan_ready rims_plan 0
scoreboard players set plan_timer rims_plan 0
scoreboard players set plan_hold rims_plan 0
scoreboard players set plan_reject rims_plan 0
scoreboard players set plan_hold_stop rims_plan 0
# 取本玩法的钩子表
data modify storage rims:plan cur set value {}
execute if score plan_game rims_plan matches 1 run data modify storage rims:plan cur set from storage rims:plan hooks.pubb
execute if score plan_game rims_plan matches 2 run data modify storage rims:plan cur set from storage rims:plan hooks.bridge
execute if score plan_game rims_plan matches 3 run data modify storage rims:plan cur set from storage rims:plan hooks.colorparty
execute if score plan_game rims_plan matches 4 run data modify storage rims:plan cur set from storage rims:plan hooks.swon
execute if score plan_game rims_plan matches 5 run data modify storage rims:plan cur set from storage rims:plan hooks.fbo
execute if score plan_game rims_plan matches 6 run data modify storage rims:plan cur set from storage rims:plan hooks.pit
execute if score plan_game rims_plan matches 7 run data modify storage rims:plan cur set from storage rims:plan hooks.duel

# 4) 受理钩子（人数、分队、清场、回等待区……）；钩子可以置 plan_reject 表达拒绝
function rims:plan/hook/admit
execute if score plan_reject rims_plan matches 1 run function rims:plan/free
# free 会同时清 plan_reject；释放后改看阶段，确保拒绝/自行释放的钩子不会掉进备场推进
execute unless score plan_phase rims_plan matches 1 run return 0

# 5) 备场钩子 → 阶段推进
function rims:plan/hook/build
scoreboard players set plan_phase rims_plan 2
# 并行模式（PUBB / SWON）：倒计时立刻开跑，跑完再等场地
execute if score plan_ticks rims_plan matches 1.. if score plan_parallel rims_plan matches 1 run function rims:plan/begin_countdown
# 不倒数且场地已经就绪（SWON 立即发车复用现成地图）：直接入场
execute if score plan_ticks rims_plan matches ..0 if score plan_ready rims_plan matches 1 run function rims:plan/enter
