# 由 signup_tick 在倒计时归零时调用：关闭报名，按当前候场人数决定是否发车。
execute unless score #state fbo_state matches 2 run return 0
execute unless score #signup fbo_tmp matches ..0 run return 0
schedule clear fbo:lobby/signup_tick
scoreboard players set #signup fbo_tmp 0
scoreboard players set #state fbo_state 0
execute store result score #pending fbo_tmp run execute if entity @a[tag=fbo_pending]
tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"报名结束：当前 ","color":"yellow"},{"score":{"name":"#pending","objective":"fbo_tmp"},"color":"gold"},{"text":" 人报名，至少需要 ","color":"yellow"},{"score":{"name":"min_players","objective":"fbo_cfg"},"color":"yellow"},{"text":" 人。","color":"yellow"}]
execute if score #pending fbo_tmp < min_players fbo_cfg run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"人数不足，本次不发车。候场名单保留，可继续 /function fbo:join，或再次 /function fbo:start 重新计时。","color":"red"}]
execute if score #pending fbo_tmp < min_players fbo_cfg run return 0
execute if score #pending fbo_tmp > max_players fbo_cfg run tellraw @a [{"text":"[FBO] 候场人数超过 max_players 上限，本次不发车。","color":"red"}]
execute if score #pending fbo_tmp > max_players fbo_cfg run return 0
function fbo:game/start
