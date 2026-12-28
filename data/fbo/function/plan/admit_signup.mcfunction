# 正常 60 秒报名受理：只在受理成功后才覆盖 mode fbo_cfg，避免拒绝时污染配置。
execute if score #req_mode fbo_tmp matches 0..2 run scoreboard players operation mode fbo_cfg = #req_mode fbo_tmp
scoreboard players set #req_mode fbo_tmp -1
scoreboard players set #state fbo_state 2
scoreboard players set #signup fbo_tmp 60
scoreboard players set #wipe_done fbo_tmp 0
scoreboard players set #debug fbo_tmp 0
tag @a remove fbo_debug_admin
