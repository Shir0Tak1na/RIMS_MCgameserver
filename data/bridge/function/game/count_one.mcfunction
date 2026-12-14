# 分队第 1 遍：只统计参赛者身上已有的队标（手动 join/red|blue、上一局残留），不做分配
# 先统计完再分配，结果才与实体遍历顺序无关（否则「人少的那队」会被还没数到的队标带偏）
# 双标签是历史 bug 的遗留（同一人 br_red + br_blue），先修成单标签，否则同一人会被算两次
execute if entity @s[tag=br_red,tag=br_blue] run tag @s remove br_blue
execute if entity @s[tag=br_red] run scoreboard players add #r br_tmp 1
execute if entity @s[tag=br_blue] run scoreboard players add #b br_tmp 1
