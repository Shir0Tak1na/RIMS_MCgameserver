# rims:plan abort 钩子（非宏）：幂等清理报名/备场/清场状态、调试配置备份、区块票据与侧栏所有权。
# 统一报名名单（rims_signup_pending）保留；取消发车不会让人掉出报名。
schedule clear fbo:lobby/signup_tick
function fbo:arena/wipe_cancel
scoreboard players set #signup fbo_tmp 0
scoreboard players set #wipe_done fbo_tmp 0
scoreboard players set #state fbo_state 0
execute if score #dev_cfg_saved fbo_tmp matches 1 run scoreboard players operation min_players fbo_cfg = #dev_min_backup fbo_tmp
execute if score #dev_cfg_saved fbo_tmp matches 1 run scoreboard players operation top_duration fbo_cfg = #dev_top_backup fbo_tmp
scoreboard players set #dev_cfg_saved fbo_tmp 0
tag @a remove fbo_debug_admin
scoreboard players set #debug fbo_tmp 0
execute in fbo:arena run function fbo:arena/release_chunks
function fbo:ui/release_sidebar
execute if score #abort_silent rims_signup matches 0 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"报名/备场已取消，未发车；候场名单保留。","color":"red"}]
scoreboard players set #abort_silent rims_signup 0
