# 退出候场（仅空闲时；对局中请等结算或由管理员中止）。
function fbo:load
execute if score #state fbo_state matches 1 run tellraw @s {"text":"[FBO] 对局进行中，暂时不能退出候场。","color":"red"}
execute if score #state fbo_state matches 1 run return 0
execute if score #state fbo_state matches 3 run tellraw @s {"text":"[FBO] 竞技场正在清理备场中，暂时不能退出候场。","color":"red"}
execute if score #state fbo_state matches 3 run return 0
execute unless entity @s[tag=fbo_pending] run tellraw @s {"text":"[FBO] 你不在候场名单里。","color":"gray"}
execute unless entity @s[tag=fbo_pending] run return 0
tag @s remove fbo_pending
tellraw @s {"text":"[FBO] 已退出候场。","color":"yellow"}
execute store result score #pending fbo_tmp run execute if entity @a[tag=fbo_pending]
execute if score #state fbo_state matches 2 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"selector":"@s","color":"yellow"},{"text":" 已退出报名，当前共 ","color":"yellow"},{"score":{"name":"#pending","objective":"fbo_tmp"},"color":"gold"},{"text":" 人。","color":"yellow"}]
