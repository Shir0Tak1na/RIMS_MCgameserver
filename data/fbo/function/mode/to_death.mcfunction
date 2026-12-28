# 选择 to_death 模式：最后存活者获胜（默认）。
function fbo:load
execute if score #state fbo_state matches 1..2 run tellraw @s {"text":"[FBO] 对局或报名进行中，不能切换模式；请等本局结束或取消报名。","color":"red"}
execute if score #state fbo_state matches 1..2 run return 0
scoreboard players set mode fbo_cfg 0
tellraw @s [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"已选择模式：","color":"gray"},{"text":"to_death","color":"gold","bold":true},{"text":"（最后存活者获胜）","color":"gray"}]
