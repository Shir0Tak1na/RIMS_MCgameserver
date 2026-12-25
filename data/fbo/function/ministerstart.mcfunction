# 管理员调试发车：自动把调用者加入候场并跳过 min_players 门槛；经 rims:plan 执行备场清场与发车。
# 调试规则：to_death 固定 10 秒（200 tick）后调用者获胜；to_top 固定 20 秒（400 tick），
# 调用者开局自动 1 分且只有调用者可以得分，保证调用者以最高分获胜。正常 fbo:start 不受影响。
function fbo:load
execute if score #state fbo_state matches 1 run tellraw @s {"text":"[FBO] 已有一局在进行中。","color":"red"}
execute if score #state fbo_state matches 1 run return 0
execute if score #state fbo_state matches 2 run tellraw @s {"text":"[FBO] 报名进行中，请等待发车或先用 /function fbo:stop 取消报名。","color":"red"}
execute if score #state fbo_state matches 2 run return 0
execute if score #state fbo_state matches 3 run tellraw @s {"text":"[FBO] 竞技场正在清理备场中，请稍候。","color":"red"}
execute if score #state fbo_state matches 3 run return 0
scoreboard players set #req_mode fbo_tmp -1
function fbo:ministerstart/open
