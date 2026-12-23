# ============================================================
# 每 tick 推进开场计划（由 rims:tick 在各玩法 tick 之后调用）
#   2 备场 → 3 倒计时 → 4 入场 → 0 空闲；5 = 倒计时归零后等场地
# ============================================================
execute if score plan_phase rims_plan matches 0 run return 0
# 阶段年龄：同一阶段连续经过多少 tick（探针用它识别卡死）
execute unless score plan_phase rims_plan = plan_last_phase rims_plan run scoreboard players set plan_age rims_plan 0
execute if score plan_phase rims_plan = plan_last_phase rims_plan run scoreboard players add plan_age rims_plan 1
scoreboard players operation plan_last_phase rims_plan = plan_phase rims_plan
# 1（受理）只会同步跑在 open 里；万一跨 tick 了，按备场继续
execute if score plan_phase rims_plan matches 1 run scoreboard players set plan_phase rims_plan 2
# 本 tick 的分派快照：tick_prepare 刚把 phase 推到 3 时，不能同 tick 又跑 tick_countdown（会吞掉 1 tick）
scoreboard players operation #tick_phase rims_plan = plan_phase rims_plan
execute if score #tick_phase rims_plan matches 2 run function rims:plan/tick_prepare
execute if score #tick_phase rims_plan matches 3 run function rims:plan/tick_countdown
execute if score #tick_phase rims_plan matches 5 run function rims:plan/tick_hold
