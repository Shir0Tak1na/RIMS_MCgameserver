# 调试直开（ministerstart）入场：发车后立即恢复配置；失败时清理调试标记（abort_start 已置 plan_reject）。
scoreboard players set #state fbo_state 0
function fbo:game/start
execute if score #dev_cfg_saved fbo_tmp matches 1 run scoreboard players operation min_players fbo_cfg = #dev_min_backup fbo_tmp
execute if score #dev_cfg_saved fbo_tmp matches 1 run scoreboard players operation top_duration fbo_cfg = #dev_top_backup fbo_tmp
scoreboard players set #dev_cfg_saved fbo_tmp 0
execute unless score #state fbo_state matches 1 run tag @a remove fbo_debug_admin
execute unless score #state fbo_state matches 1 run scoreboard players set #debug fbo_tmp 0
