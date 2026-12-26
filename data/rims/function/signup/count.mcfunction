# 统计当前 #game 的在线报名人数 → #pending
scoreboard players set #pending rims_signup 0
execute as @a[tag=rims_signup_pending] if score @s rims_signup_game = #game rims_signup run scoreboard players add #pending rims_signup 1
