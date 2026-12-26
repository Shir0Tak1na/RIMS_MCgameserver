# 倒计时开始（rims:plan 的 countdown_start 钩子）：mode 1 报名播报；mode 2 保留旧大厅提示
execute if score plan_mode rims_plan matches 2 run tellraw @a {"text":"[战桥] 场地已就绪，大厅等待开始，倒计时结束后入场。","color":"aqua"}
execute if score plan_mode rims_plan matches 1 run function bridge:signup/limits
execute if score plan_mode rims_plan matches 1 run function rims:signup/announce
function rims:music/lobby
