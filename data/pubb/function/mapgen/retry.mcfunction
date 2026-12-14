# 重试循环：逐条取 retry[0] 重放；列表空了收尾
# 先清掉上一格残留的 job：否则重试队列为空时会把最后一个模块再放一遍
data remove storage pubb:mapgen job
execute if data storage pubb:mapgen retry[0] run data modify storage pubb:mapgen job set from storage pubb:mapgen retry[0]
execute if data storage pubb:mapgen retry[0] run data remove storage pubb:mapgen retry[0]
execute if data storage pubb:mapgen job run function pubb:mapgen/retry_one with storage pubb:mapgen job
execute if data storage pubb:mapgen job run data remove storage pubb:mapgen job
execute if data storage pubb:mapgen retry[0] run schedule function pubb:mapgen/retry 1t
execute unless data storage pubb:mapgen retry[0] run function pubb:mapgen/finish
