# 由 rims:plan/enter 在报名倒计时归零时调用：关闭报名，按当前候场人数决定发车或拒绝本次计划。
execute unless score plan_game rims_plan matches 5 run return 0
execute unless score plan_phase rims_plan matches 4 run return 0
execute unless score plan_mode rims_plan matches 1 run return 0
execute unless score #state fbo_state matches 2 run scoreboard players set plan_reject rims_plan 1
execute unless score #state fbo_state matches 2 run return 0
schedule clear fbo:lobby/signup_tick
scoreboard players set #signup fbo_tmp 0
scoreboard players set #state fbo_state 0
execute store result score #pending fbo_tmp run execute if entity @a[tag=fbo_pending]
tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"报名结束：当前 ","color":"yellow"},{"score":{"name":"#pending","objective":"fbo_tmp"},"color":"gold"},{"text":" 人报名，至少需要 ","color":"yellow"},{"score":{"name":"min_players","objective":"fbo_cfg"},"color":"yellow"},{"text":" 人。","color":"yellow"}]
execute if score #pending fbo_tmp < min_players fbo_cfg run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"人数不足，本次不发车。候场名单保留，可继续 /function fbo:join，或再次 /function fbo:start 重新计时。","color":"red"}]
execute if score #pending fbo_tmp < min_players fbo_cfg run scoreboard players set plan_reject rims_plan 1
execute if score #pending fbo_tmp < min_players fbo_cfg run return 0
execute if score #pending fbo_tmp > max_players fbo_cfg run tellraw @a [{"text":"[FBO] 候场人数超过 max_players 上限，本次不发车。","color":"red"}]
execute if score #pending fbo_tmp > max_players fbo_cfg run scoreboard players set plan_reject rims_plan 1
execute if score #pending fbo_tmp > max_players fbo_cfg run return 0
function fbo:game/start
