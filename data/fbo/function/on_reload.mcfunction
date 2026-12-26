# 仅由 rims:load 在 /reload 时调用（不可被 join/start/stop/status 等常规入口调用）。
# rims:plan/load 在 /reload 时会把计划槽归零，因此这里要清理孤立的报名(2)或备场清场(3)状态。
execute if score #state fbo_state matches 2..3 run schedule clear fbo:lobby/signup_tick
execute if score #state fbo_state matches 2..3 run function fbo:arena/wipe_cancel
execute if score #state fbo_state matches 2..3 run scoreboard players set #signup fbo_tmp 0
execute if score #state fbo_state matches 2..3 run scoreboard players set #wipe_done fbo_tmp 0
execute if score #state fbo_state matches 2..3 run scoreboard players set #state fbo_state 0
execute if score #dev_cfg_saved fbo_tmp matches 1 run scoreboard players operation min_players fbo_cfg = #dev_min_backup fbo_tmp
execute if score #dev_cfg_saved fbo_tmp matches 1 run scoreboard players operation top_duration fbo_cfg = #dev_top_backup fbo_tmp
execute if score #dev_cfg_saved fbo_tmp matches 1 run scoreboard players set #dev_cfg_saved fbo_tmp 0
execute if score #state fbo_state matches 0 run tag @a remove fbo_debug_admin
execute if score #state fbo_state matches 0 run scoreboard players set #debug fbo_tmp 0
execute if score #state fbo_state matches 0 in fbo:arena run function fbo:arena/release_chunks
# 空闲时确保不遗留空占的侧栏所有权；to_top 进行中时确保与侧栏所有权栈一致。
execute if score #state fbo_state matches 0 run function fbo:ui/release_sidebar
execute if score #state fbo_state matches 1 if score #mode fbo_tmp matches 1 run function fbo:ui/acquire_score

# 旧版 FBO 私有候场标签已废弃；报名名单统一在 rims_signup_pending，这里仅迁移清理旧标签。
tag @a remove fbo_pending
