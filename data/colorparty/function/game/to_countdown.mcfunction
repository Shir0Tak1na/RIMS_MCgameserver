# 大厅等待倒计时开始（rims:plan 的 countdown_start 钩子）
# 场地已经就绪（parallel=0）；玩家此时在主世界等待区，入场由 colorparty:plan/enter → round/first 的 tp_random 完成
scoreboard players set state cp_state 2
execute if score plan_phase rims_plan matches 1..5 run scoreboard players operation #countdown cp_tmp = plan_timer rims_plan
execute unless score plan_phase rims_plan matches 1..5 run scoreboard players set #countdown cp_tmp 60
execute unless score plan_phase rims_plan matches 1..5 run title @a title {"text":"3","color":"aqua","bold":true}
scoreboard players set round cp_round 0
function colorparty:ui/setup
# 统一报名/直开大厅倒计时：顶部只显示 rims:lobby（由 rims:plan 刷新）；本玩法自己的回合条先隐藏，round/start 时 ui/update 恢复
bossbar set colorparty:round visible false
execute if score plan_mode rims_plan matches 1 run function colorparty:signup/limits
execute if score plan_mode rims_plan matches 1 run function rims:signup/announce
execute unless score plan_mode rims_plan matches 1 run tellraw @a {"text":"[色盲派对] 场地已就绪，大厅等待开始，倒计时结束后入场。","color":"aqua"}
