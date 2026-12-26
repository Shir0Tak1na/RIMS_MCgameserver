# 内部辅助：统一通过 rims:plan/open 发起 ministerstart 调试直开（mode=2，备好即入场）。
scoreboard players set req_game rims_plan 5
scoreboard players set req_mode rims_plan 2
scoreboard players set req_parallel rims_plan 0
scoreboard players set req_ticks rims_plan 0
scoreboard players set req_hold_max rims_plan 0
scoreboard players set req_force rims_plan 0
function rims:plan/open
scoreboard players set #req_mode fbo_tmp -1
