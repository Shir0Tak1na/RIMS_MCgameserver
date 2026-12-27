# 兼容旧播报入口：按统一报名名单读出当前人数并播报报名/退出按钮。只读，不修改报名状态。
execute unless score #state fbo_state matches 2 run return 0
function fbo:signup/limits
function rims:signup/count
scoreboard players operation #pending fbo_tmp = #pending rims_signup
tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"报名中：剩余 ","color":"yellow"},{"score":{"name":"#signup","objective":"fbo_tmp"},"color":"gold"},{"text":" 秒，已报名 ","color":"yellow"},{"score":{"name":"#pending","objective":"fbo_tmp"},"color":"gold"},{"text":" 人。 ","color":"yellow"},{"text":"[点击报名]","color":"green","bold":true,"click_event":{"action":"run_command","command":"/function fbo:join"},"hover_event":{"action":"show_text","value":"点击立即加入本局报名"}},{"text":" ","color":"gray"},{"text":"[退出报名]","color":"red","bold":true,"click_event":{"action":"run_command","command":"/function fbo:leave"},"hover_event":{"action":"show_text","value":"点击退出报名或候场"}}]
