# 把一名玩家原子地改判为红队，并同步 #r / #b
# （balance 用快照 #diff 决策，不受这里的累加影响；split / join_now 需要的是实时人数）
tag @s remove br_blue
tag @s add br_red
scoreboard players remove #b br_tmp 1
scoreboard players add #r br_tmp 1
