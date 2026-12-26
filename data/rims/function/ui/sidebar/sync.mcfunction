# 同步 sidebar 显示：优先栈顶 owner；栈空时按仍在运行的玩法回退；最后回退 default_sidebar；无默认则清空。
execute if data storage rims:ui stack[-1].obj run data modify storage rims:ui apply_req set value {}
execute if data storage rims:ui stack[-1].obj run data modify storage rims:ui apply_req.obj set from storage rims:ui stack[-1].obj
execute if data storage rims:ui stack[-1].obj run function rims:ui/sidebar/apply with storage rims:ui apply_req
execute if data storage rims:ui stack[-1].obj run return 1

# 栈空时兜底检测仍在进行中的玩法，避免误抢其他未接入栈的玩法侧栏
execute if score state br_state matches 1..5 run scoreboard objectives setdisplay sidebar br_score
execute if score state br_state matches 1..5 run return 1
execute if score state cp_state matches 1..6 run scoreboard objectives setdisplay sidebar cp_hud
execute if score state cp_state matches 1..6 run return 1
execute if score #state swon_state matches 1..6 run scoreboard objectives setdisplay sidebar swon_hud
execute if score #state swon_state matches 1..6 run return 1
execute if score #state fbo_state matches 1 if score #mode fbo_tmp matches 1 run scoreboard objectives setdisplay sidebar fbo_score
execute if score #state fbo_state matches 1 if score #mode fbo_tmp matches 1 run return 1

# 回退到已注册的默认侧栏（如 PUBB 的 rims_hud）
execute if data storage rims:ui default_sidebar run data modify storage rims:ui apply_req set value {}
execute if data storage rims:ui default_sidebar run data modify storage rims:ui apply_req.obj set from storage rims:ui default_sidebar
execute if data storage rims:ui default_sidebar run function rims:ui/sidebar/apply with storage rims:ui apply_req
execute if data storage rims:ui default_sidebar run return 1

# 独立部署且无默认侧栏时清空显示槽
scoreboard objectives setdisplay sidebar
return 1
