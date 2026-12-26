# rims:plan build 钩子（非宏）：启动 6×6 区块分 tick 清场，清完后由 wipe_step 调 build_after_wipe 建图并 ready。
scoreboard players set #wipe_cb duel_tmp 1
function duel:arena/wipe_start
