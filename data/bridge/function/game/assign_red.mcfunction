# 把一个还没分队的人放进红队，并同步人数（split_one / join_now 共用）
tag @s remove br_blue
tag @s add br_red
scoreboard players add #r br_tmp 1
