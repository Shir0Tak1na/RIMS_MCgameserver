# 取消正在进行的分 tick 清场（幂等）。
schedule clear fbo:arena/wipe_step
scoreboard players set #wipe_active fbo_tmp 0
scoreboard players set #wipe_mode fbo_tmp 0
scoreboard players set #wipe_y fbo_tmp 0
