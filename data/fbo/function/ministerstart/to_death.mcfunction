# 调试直达：先选择 to_death，再由调用者发起调试局（固定 10 秒后调用者获胜）。
function fbo:load
execute if score #state fbo_state matches 2 run tellraw @s {"text":"[FBO] 报名进行中，请等待发车或先用 /function fbo:stop 取消报名。","color":"red"}
execute if score #state fbo_state matches 2 run return 0
execute if score #state fbo_state matches 0 run function fbo:mode/to_death
execute if score #state fbo_state matches 0 run function fbo:ministerstart
