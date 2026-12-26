# rims:plan build 钩子（非宏）：启动分 tick 清场，完成后由 wipe_step 回调 rims:plan/ready。
scoreboard players set #wipe_mode fbo_tmp 1
function fbo:arena/wipe_start
