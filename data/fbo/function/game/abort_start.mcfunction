# 发车中止统一清理：用于地图解析失败、建图失败或人数异常。
# 绝不触碰统一报名名单 rims_signup_pending：报名玩家留在主世界，不加 fbo_participant/fbo_alive，不传送，不发装备，不启 game/tick。
schedule clear fbo:game/tick
schedule clear fbo:lobby/signup_tick
function fbo:arena/wipe_cancel
scoreboard players set #state fbo_state 0
scoreboard players set #signup fbo_tmp 0
scoreboard players set #wipe_done fbo_tmp 0
# 若为 ministerstart 调试发车，恢复临时修改的 min_players / top_duration 并清调试标记。
execute if score #dev_cfg_saved fbo_tmp matches 1 run scoreboard players operation min_players fbo_cfg = #dev_min_backup fbo_tmp
execute if score #dev_cfg_saved fbo_tmp matches 1 run scoreboard players operation top_duration fbo_cfg = #dev_top_backup fbo_tmp
scoreboard players set #dev_cfg_saved fbo_tmp 0
tag @a remove fbo_debug_admin
scoreboard players set #debug fbo_tmp 0
# 清理维度残留与区块票据；仅在地图 meta 已注册时调用可选 #fbo:map/cleanup。
execute if score #map_ok fbo_tmp matches 1 in fbo:arena run function #fbo:map/cleanup
scoreboard players set #map_ok fbo_tmp 0
execute in fbo:arena run function fbo:arena/clear_drops
execute in fbo:arena run function fbo:blocks/clear_all
execute in fbo:arena run function fbo:arena/release_chunks
# 幂等释放 FBO 侧栏所有权。
function fbo:ui/release_sidebar
# 仅在 FBO 自己持有 rims:plan 槽位时处理（Issue #9 防误伤其他玩法）。
# phase 4（正处于 rims:plan/enter 内）置 plan_reject 交由 rims:plan/enter 走 cancel 记录结果 2 并释放；
# 其他阶段直接 release。
execute if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 4 run scoreboard players set #abort_silent rims_signup 1
execute if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 4 run scoreboard players set plan_reject rims_plan 1
execute if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 1..3 run function rims:plan/release
execute if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 5 run function rims:plan/release
