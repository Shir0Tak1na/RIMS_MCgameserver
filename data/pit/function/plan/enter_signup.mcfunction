# 报名倒计时结束：校验人数 → 达到门槛才建场并让所有报名者入场（候选名单保留到这一刻才消费）
function pit:signup/limits
function rims:signup/admit_check
execute if score plan_reject rims_plan matches 1 run return 0
function pit:session/begin
execute as @a[tag=rims_signup_pending,scores={rims_signup_game=6}] run function pit:player/enter
