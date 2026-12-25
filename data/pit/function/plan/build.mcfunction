# 备场钩子：
#   mode 1（报名）：此时只做报名等待，不占区块/不重建场地；同步标记就绪，让计划直接推进报名倒计时
#   mode 2（直开/旧入口）：同步重建场地并建立会话，完成后立即报告就绪
execute if score plan_mode rims_plan matches 1 run function rims:plan/ready
execute if score plan_mode rims_plan matches 1 run return 0
function pit:session/begin
function rims:plan/ready
