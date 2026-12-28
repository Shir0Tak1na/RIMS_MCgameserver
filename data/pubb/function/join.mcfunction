# 玩家入口：加入 PUBB 报名/候场（空闲时可预报名，倒计时中点击按钮调用）
# FBO 式流程：管理员 pubb:start 开启报名 → 玩家 pubb:join/leave → 倒计时结束人数达标自动发车
execute if score state rims_game matches 3..7 run tellraw @s {"text":"[Game] 对局进行中，请等本局结束后再加入。","color":"red"}
execute if score state rims_game matches 3..7 run return 0
function pubb:signup/limits
function rims:signup/join_player
