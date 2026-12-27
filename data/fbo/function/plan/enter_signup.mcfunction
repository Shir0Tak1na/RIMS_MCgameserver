# 报名模式入场：由 rims:plan/enter 在倒计时归零时调用；统一校验人数，达标后 fbo:game/start 把在线报名者转为参赛者。
execute unless score plan_mode rims_plan matches 1 run return 0
scoreboard players set #signup fbo_tmp 0
scoreboard players set #state fbo_state 0
function fbo:signup/limits
function rims:signup/admit_check
execute if score plan_reject rims_plan matches 1 run return 0
function fbo:game/start
