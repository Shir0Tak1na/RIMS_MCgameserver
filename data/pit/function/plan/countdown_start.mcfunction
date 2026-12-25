# 报名倒计时开始（计划 countdown_start 钩子，仅 mode 1 会走到这里）
execute unless score plan_mode rims_plan matches 1 run return 0
function pit:signup/limits
function rims:signup/announce
function rims:music/lobby
