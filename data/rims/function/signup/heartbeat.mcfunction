# 在线报名候场心跳：先淘汰本次上线重连后还未刷新过心跳的旧候场，再推进心跳并刷新当前在线候场者。
execute as @a[tag=rims_signup_pending] unless score @s rims_signup_seen = #clock rims_signup run function rims:signup/expire_stale
scoreboard players add #clock rims_signup 1
execute as @a[tag=rims_signup_pending] run scoreboard players operation @s rims_signup_seen = #clock rims_signup
