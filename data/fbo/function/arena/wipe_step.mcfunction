# 分 tick 清场推进器：每 tick 清 4 段（28 层）；全部清完后清理实体并按 #wipe_mode 回调。
execute unless score #wipe_active fbo_tmp matches 1 run return 0
function fbo:arena/wipe_step_one
function fbo:arena/wipe_step_one
function fbo:arena/wipe_step_one
function fbo:arena/wipe_step_one
execute if score #wipe_y fbo_tmp matches ..319 run schedule function fbo:arena/wipe_step 1t
execute if score #wipe_y fbo_tmp matches ..319 run return 0
# 全高清空完毕：清掉独占维度内的所有非玩家实体
execute in fbo:arena run kill @e[type=!minecraft:player]
scoreboard players set #wipe_active fbo_tmp 0
scoreboard players set #wipe_done fbo_tmp 1
scoreboard players operation #wipe_cb fbo_tmp = #wipe_mode fbo_tmp
scoreboard players set #wipe_mode fbo_tmp 0
# 回调 1：rims:plan 备场完成（仅在 FBO 仍持有计划槽时）
execute if score #wipe_cb fbo_tmp matches 1 if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 1..5 run function rims:plan/ready
# 回调 2：mapgen/all 手动预览
execute if score #wipe_cb fbo_tmp matches 2 run scoreboard players set #state fbo_state 0
execute if score #wipe_cb fbo_tmp matches 2 run scoreboard players set #wipe_done fbo_tmp 0
execute if score #wipe_cb fbo_tmp matches 2 in fbo:arena run function fbo:mapgen/run
# 回调 3：绕过 rims:plan 直调 fbo:game/start
execute if score #wipe_cb fbo_tmp matches 3 run scoreboard players set #state fbo_state 0
execute if score #wipe_cb fbo_tmp matches 3 run function fbo:game/start
