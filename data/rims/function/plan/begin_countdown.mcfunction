# 备场完成 → 倒计时（没配倒计时就直接入场）
scoreboard players set plan_phase rims_plan 3
execute if score plan_ticks rims_plan matches 1.. run scoreboard players operation plan_timer rims_plan = plan_ticks rims_plan
# 五报名玩法统一：同一条大厅倒数 BossBar、同一组 lobby 音乐（不再由各玩法各自建条/放歌）
execute if score plan_ticks rims_plan matches 1.. run function rims:lobby/start
execute if score plan_ticks rims_plan matches 1.. run function rims:plan/hook/countdown_start
execute if score plan_ticks rims_plan matches 1.. run function rims:music/lobby
execute if score plan_ticks rims_plan matches 1.. run function rims:lobby/tick
execute if score plan_ticks rims_plan matches ..0 run function rims:plan/enter
