# 选择 to_top 模式：限时、无限立即复活、击落对手得分，时间到时分最高者获胜。
function fbo:load
execute if score #state fbo_state matches 1..2 run tellraw @s {"text":"[FBO] 对局或报名进行中，不能切换模式；请等本局结束或取消报名。","color":"red"}
execute if score #state fbo_state matches 1..2 run return 0
scoreboard players set mode fbo_cfg 1
tellraw @s [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"已选择模式：","color":"gray"},{"text":"to_top","color":"gold","bold":true},{"text":"（限时 ","color":"gray"},{"score":{"name":"top_duration","objective":"fbo_cfg"},"color":"yellow"},{"text":" 秒，最高分获胜）","color":"gray"}]
