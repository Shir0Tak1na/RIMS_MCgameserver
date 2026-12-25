# 兼容入口：统一路由到 rims:plan/open（避免任何直接调用绕过全局互斥）。
function fbo:load
scoreboard players set #req_mode fbo_tmp -1
scoreboard players set req_game rims_plan 5
scoreboard players set req_mode rims_plan 1
scoreboard players set req_parallel rims_plan 1
scoreboard players set req_ticks rims_plan 1200
scoreboard players set req_hold_max rims_plan 0
scoreboard players set req_force rims_plan 0
function rims:plan/open
