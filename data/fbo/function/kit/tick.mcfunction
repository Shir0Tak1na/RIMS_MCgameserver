# 对局中每 tick 在 fbo:arena 调用：累计掉箭、末影珍珠与补装计时，触发后由各自函数归零。
scoreboard players add #arrow_timer fbo_tmp 1
execute if score #arrow_timer fbo_tmp >= arrow_interval fbo_cfg run function fbo:kit/drop_arrow
scoreboard players add #pearl_timer fbo_tmp 1
execute if score #pearl_timer fbo_tmp >= pearl_interval fbo_cfg run function fbo:kit/drop_pearl
scoreboard players add #kit_timer fbo_tmp 1
execute if score #kit_timer fbo_tmp >= refill_interval fbo_cfg run function fbo:kit/refill_all
