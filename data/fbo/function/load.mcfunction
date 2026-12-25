# Force Back Others：FBO 自己的初始化。可重复调用，不修改任何原版/其他玩法设置。
# 注意：join/leave/start/stop/status 都会调用本函数，绝对不能在这里重置 #state=2 或 #state=3。
scoreboard objectives add fbo_state dummy
scoreboard objectives add fbo_cfg dummy
scoreboard objectives add fbo_tmp dummy
scoreboard objectives add fbo_alive dummy
scoreboard objectives add fbo_slot dummy
scoreboard objectives add fbo_wins dummy
scoreboard objectives add fbo_py dummy
scoreboard objectives add fbo_rx dummy
scoreboard objectives add fbo_ry dummy
scoreboard objectives add fbo_rz dummy
scoreboard objectives add fbo_score dummy "FBO 得分"
scoreboard objectives add fbo_last_hit dummy
scoreboard objectives add fbo_hit_time dummy
scoreboard objectives add fbo_wool_age dummy
scoreboard objectives add fbo_meta dummy
scoreboard objectives add fbo_mapgen dummy
execute unless score #state fbo_state matches 0.. run scoreboard players set #state fbo_state 0
execute unless score #elapsed fbo_tmp matches 0.. run scoreboard players set #elapsed fbo_tmp 0
scoreboard players add #debug fbo_tmp 0
# 报名倒计时（秒）。0 表示当前没有报名；旧存档首次加载时补 0。
execute unless score #signup fbo_tmp matches 0.. run scoreboard players set #signup fbo_tmp 0
# 备场分 tick 清场 / 调试配置备份 / 羊毛边界 / 开场请求模式 默认值
execute unless score #wipe_active fbo_tmp matches 0.. run scoreboard players set #wipe_active fbo_tmp 0
execute unless score #wipe_done fbo_tmp matches 0.. run scoreboard players set #wipe_done fbo_tmp 0
execute unless score #wipe_mode fbo_tmp matches 0.. run scoreboard players set #wipe_mode fbo_tmp 0
execute unless score #dev_cfg_saved fbo_tmp matches 0.. run scoreboard players set #dev_cfg_saved fbo_tmp 0
execute unless score #wool_has_bounds fbo_tmp matches 0.. run scoreboard players set #wool_has_bounds fbo_tmp 0
execute unless score #abort_silent fbo_tmp matches 0.. run scoreboard players set #abort_silent fbo_tmp 0
execute unless score #req_mode fbo_tmp matches -2147483648.. run scoreboard players set #req_mode fbo_tmp -1
function fbo:config/defaults
