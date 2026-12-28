# 管理员入口：开启 60 秒报名（与 FBO 相同，报名阶段重复调用不会重置）
# 想跳过报名直接开（调试/强制重开 PUBB）： /function pubb:game/run
# 互斥、倒计时、建图门禁、建图失败处理都在 rims:plan；PUBB 只提供各阶段钩子（pubb:plan/*）
scoreboard players set req_game rims_plan 1
scoreboard players set req_mode rims_plan 1
scoreboard players set req_parallel rims_plan 1
scoreboard players set req_ticks rims_plan 1200
scoreboard players set req_hold_max rims_plan 400
scoreboard players set req_force rims_plan 0
function rims:plan/open
