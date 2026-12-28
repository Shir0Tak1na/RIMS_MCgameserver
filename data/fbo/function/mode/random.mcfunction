# 选择 random：下一局发车时由 game/start 随机抽取 to_death 或 to_top。
function fbo:load
execute if score #state fbo_state matches 1..2 run tellraw @s {"text":"[FBO] 对局或报名进行中，不能切换模式；请等本局结束或取消报名。","color":"red"}
execute if score #state fbo_state matches 1..2 run return 0
scoreboard players set mode fbo_cfg 2
tellraw @s [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"已选择模式：","color":"gray"},{"text":"random","color":"light_purple","bold":true},{"text":"（发车时随机抽取 to_death 或 to_top）","color":"gray"}]
