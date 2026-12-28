# to_top 每 tick 调用（fbo:arena）：把剩余秒数刷新到 actionbar；侧栏 fbo_score 由计分板自动显示。
# 调试局的 #top_total 由 ministerstart 临时把 top_duration 设为 20 秒后换算为 400 tick，无需在这里分支。
scoreboard players operation #top_left fbo_tmp = #top_total fbo_tmp
scoreboard players operation #top_left fbo_tmp -= #elapsed fbo_tmp
scoreboard players add #top_left fbo_tmp 19
execute if score #top_left fbo_tmp matches ..-1 run scoreboard players set #top_left fbo_tmp 0
scoreboard players operation #top_left fbo_tmp /= #20 fbo_tmp
title @a[tag=fbo_participant] actionbar [{"text":"to_top · 剩余 ","color":"yellow"},{"score":{"name":"#top_left","objective":"fbo_tmp"},"color":"aqua"},{"text":" 秒","color":"yellow"}]
