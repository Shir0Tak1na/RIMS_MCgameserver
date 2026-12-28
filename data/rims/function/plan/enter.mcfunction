# 入场：调用玩法入场钩子，然后释放计划槽（之后归玩法自己的状态机管）
scoreboard players set plan_phase rims_plan 4
# 先停大厅曲，入场钩子随后会放本局的 cue
function rims:music/stop
# 通用大厅倒数条也在入场这一刻移除，之后归玩法自己的对局 BossBar / 侧栏
function rims:lobby/stop
function rims:plan/hook/enter
# 入场钩子可以反悔（例如报名大厅到最后没人报名）：按取消收场
# 注意 cancel → free 会把 plan_phase 清成 0、plan_reject 清成 0，所以这里必须看 phase
execute if score plan_reject rims_plan matches 1 run function rims:plan/cancel
execute unless score plan_phase rims_plan matches 4 run return 0
scoreboard players operation plan_last_game rims_plan = plan_game rims_plan
scoreboard players set plan_last_result rims_plan 0
function rims:plan/free
