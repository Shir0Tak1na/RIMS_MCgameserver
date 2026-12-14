# 把一名玩家原子地改判为蓝队，并同步 #r / #b
# （balance 用快照 #diff 决策，不受这里的累加影响；split / join_now 需要的是实时人数）
tag @s remove br_red
tag @s add br_blue
scoreboard players remove #r br_tmp 1
scoreboard players add #b br_tmp 1
