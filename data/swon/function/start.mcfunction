# 发车 = 先按报名名单入场（维度 / 个人重生点），再开局
# 立即发车走通用开场计划管理器（rims:plan，mode 2：不倒数、场地就绪即入场）：
#   受理 = swon:plan/admit_start（对局中 1..5 拒绝；报名中 6 允许；场地现成就不再重建）
#   备场 = swon:plan/build；入场 = swon:lobby/finish（dim/enter + game/start）
# 手动 /execute in swon:arena 进去的人仍会被 game/start 计入，所以不带标签也能像以前那样开
scoreboard players set req_game rims_plan 4
scoreboard players set req_mode rims_plan 2
scoreboard players set req_parallel rims_plan 0
scoreboard players set req_ticks rims_plan 0
scoreboard players set req_hold_max rims_plan 0
scoreboard players set req_force rims_plan 1
function rims:plan/open
