# 管理员命令：中止当前对局并送回所有参赛者。
function fbo:load
# 自己的开场计划仍在途中（尤其是报名倒计时）：先走计划取消，让 abort 钩子退出报名并释放槽位。
scoreboard players set #plan_active fbo_tmp 0
execute if score plan_game rims_plan matches 5 if score plan_phase rims_plan matches 1..5 run scoreboard players set #plan_active fbo_tmp 1
execute if score #plan_active fbo_tmp matches 1 run function rims:plan/cancel
execute if score #plan_active fbo_tmp matches 1 run return 0
function fbo:game/stop
# 正式对局入场后计划槽已释放，末尾不再按 plan_game 兜底 release：
# plan_game 会保留「最近一次计划」的玩法编号（可能是别的玩法占用时被拒的 FBO 请求），
# 此时调用 release 会把其他玩法正在播放的音乐停掉。仍在途的 FBO 计划已在上方由 phase 1..5 判定并走 cancel 释放。
