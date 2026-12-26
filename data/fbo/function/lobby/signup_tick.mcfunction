# 兼容旧调度入口：报名期间转调统一报名 tick（整秒去重与统一倒计时/报名人数播报）。倒计时和入场仍由 rims:plan 负责。
execute unless score #state fbo_state matches 2 run return 0
function fbo:signup/limits
function rims:signup/tick
