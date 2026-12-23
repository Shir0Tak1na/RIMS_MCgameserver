# 自己的计划还在途中（报名大厅 / swon:start 备场阶段 #state 仍为 0）：必须走 abort 收场，
# 否则只 release 会留下建图 schedule 与 UI/标签（swon:game/stop 在 #state=0 时直接 return）
execute if score plan_game rims_plan matches 4 if score plan_phase rims_plan matches 1..5 run function rims:plan/cancel
execute if score plan_game rims_plan matches 4 if score plan_phase rims_plan matches 1..5 run return 0
execute in swon:arena run function swon:game/stop
# 中止即释放开场计划槽（报名大厅 / 建图阶段也要能干净退出）
function rims:plan/release
