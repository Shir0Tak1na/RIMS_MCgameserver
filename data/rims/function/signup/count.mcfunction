# 统计当前 #game 的在线报名人数：主报名位 → #pending；辅助报名位（role=2，目前仅 Duel 观战位） → #aux_pending
function rims:signup/heartbeat
scoreboard players set #pending rims_signup 0
scoreboard players set #aux_pending rims_signup 0
execute as @a[tag=rims_signup_pending] if score @s rims_signup_game = #game rims_signup unless score @s rims_signup_role matches 2 run scoreboard players add #pending rims_signup 1
execute as @a[tag=rims_signup_pending] if score @s rims_signup_game = #game rims_signup if score @s rims_signup_role matches 2 run scoreboard players add #aux_pending rims_signup 1
