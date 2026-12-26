# 管理员命令 /function pit:stop；可重复执行。
function pit:load
# 自己的开场计划仍在途：先走通用取消，abort 钩子会清理已建立的会话并释放槽位
execute if score plan_phase rims_plan matches 1..5 if score plan_game rims_plan matches 6 run function rims:plan/cancel
function pit:session/stop
