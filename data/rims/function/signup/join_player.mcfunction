# 主报名位（正常参赛位）统一入口：等价于 #role=1。
# 观战位等辅助报名位由玩法调用 rims:signup/join_aux（目前仅 Duel 观战位使用）。
scoreboard players set #role rims_signup 1
function rims:signup/join_player_core
