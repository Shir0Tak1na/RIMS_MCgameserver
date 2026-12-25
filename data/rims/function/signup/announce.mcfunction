# 报名倒计时开始（各玩法 countdown_start 在 mode 1 下调用）
function rims:signup/count
scoreboard players operation #sec rims_signup = plan_timer rims_plan
scoreboard players operation #sec rims_signup /= #20 rims_signup
scoreboard players operation #last_sec rims_signup = #sec rims_signup
tellraw @a [{"text":"[RIMS] ","color":"gold","bold":true},{"text":"报名开始！点击 ","color":"green"},{"text":"[点击报名]","color":"green","bold":true,"click_event":{"action":"run_command","command":"/function rims:signup/join"},"hover_event":{"action":"show_text","value":"加入当前玩法的报名"}},{"text":" 加入，或点击 ","color":"gray"},{"text":"[退出报名]","color":"red","bold":true,"click_event":{"action":"run_command","command":"/function rims:signup/leave"},"hover_event":{"action":"show_text","value":"退出报名候场"}},{"text":" 退出。","color":"gray"}]
tellraw @a [{"text":"[RIMS] ","color":"gold","bold":true},{"text":"当前已报名 ","color":"gray"},{"score":{"name":"#pending","objective":"rims_signup"},"color":"gold"},{"text":" 人；至少 ","color":"gray"},{"score":{"name":"#min","objective":"rims_signup"},"color":"gray"},{"text":" 人发车，最多 ","color":"gray"},{"score":{"name":"#max","objective":"rims_signup"},"color":"gray"},{"text":" 人，倒计时 ","color":"gray"},{"score":{"name":"#sec","objective":"rims_signup"},"color":"yellow"},{"text":" 秒。","color":"gray"}]
