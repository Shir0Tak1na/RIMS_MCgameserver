# 由管理员 fbo:stop 在报名(2)或备场清场(3)阶段调用：立刻取消倒计时/清场，不发车；候场名单保留。
execute unless score #state fbo_state matches 2..3 run return 0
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
execute if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 1..5 run function rims:plan/release
tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"管理员已取消本次报名/备场，未发车；候场名单保留。","color":"red"}]
