# 启动分 tick 清场（每 tick 4 段 × 7 层 = 28 层，峰值 114,688 格；共 55 段，约 14 tick 完成）。
# 调用前需先设 #wipe_mode fbo_tmp：1=rims:plan/ready，2=mapgen/all 预览，3=直调 game/start。
schedule clear fbo:arena/wipe_step
execute in fbo:arena run function fbo:arena/reserve_chunks
scoreboard players set #wipe_active fbo_tmp 1
scoreboard players set #wipe_done fbo_tmp 0
scoreboard players set #wipe_y fbo_tmp -64
function fbo:arena/wipe_step
