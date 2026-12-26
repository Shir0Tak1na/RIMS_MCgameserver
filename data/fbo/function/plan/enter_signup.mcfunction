# 报名模式入场：检查人数范围，达标后进入 fbo:game/start；否则静默拒绝由 rims:plan/enter 走 cancel 收场。
scoreboard players set #signup fbo_tmp 0
scoreboard players set #state fbo_state 0
execute store result score #pending fbo_tmp run execute if entity @a[tag=fbo_pending]
tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"报名结束：当前 ","color":"yellow"},{"score":{"name":"#pending","objective":"fbo_tmp"},"color":"gold"},{"text":" 人报名，至少需要 ","color":"yellow"},{"score":{"name":"min_players","objective":"fbo_cfg"},"color":"yellow"},{"text":" 人。","color":"yellow"}]
execute if score #pending fbo_tmp < min_players fbo_cfg run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"人数不足，本次不发车。候场名单保留，可继续 /function fbo:join，或再次 /function fbo:start 重新计时。","color":"red"}]
execute if score #pending fbo_tmp < min_players fbo_cfg run scoreboard players set #abort_silent fbo_tmp 1
execute if score #pending fbo_tmp < min_players fbo_cfg run scoreboard players set plan_reject rims_plan 1
execute if score #pending fbo_tmp < min_players fbo_cfg run return 0
execute if score #pending fbo_tmp > max_players fbo_cfg run tellraw @a [{"text":"[FBO] 候场人数超过 max_players 上限，本次不发车。","color":"red"}]
execute if score #pending fbo_tmp > max_players fbo_cfg run scoreboard players set #abort_silent fbo_tmp 1
execute if score #pending fbo_tmp > max_players fbo_cfg run scoreboard players set plan_reject rims_plan 1
execute if score #pending fbo_tmp > max_players fbo_cfg run return 0
function fbo:game/start
