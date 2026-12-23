# 建图完成回调：玩法在自己的「场地就绪」处调用（幂等）
# 受理阶段也接受：swon 立即发车时，受理钩子发现场地现成就会直接调它
execute unless score plan_phase rims_plan matches 1..5 run return 0
scoreboard players set plan_ready rims_plan 1
