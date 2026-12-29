# 辅助报名位入口（目前仅 Duel 观战位使用）：#role=2。
# 观战位与主报名位共用 rims_signup_pending / rims_signup_game=7，但只计入 #aux_pending，不占主报名位的 #min/#max。
scoreboard players set #role rims_signup 2
function rims:signup/join_player_core
