# 重试循环：逐条取 retry[0] 重放；列表空了收尾
# 先清掉上一格残留的 job：否则重试队列为空时会把最后一个模块再放一遍
data remove storage rims:mapgen job
execute if data storage rims:mapgen retry[0] run data modify storage rims:mapgen job set from storage rims:mapgen retry[0]
execute if data storage rims:mapgen retry[0] run data remove storage rims:mapgen retry[0]
execute if data storage rims:mapgen job run function rims:mapgen/retry_one with storage rims:mapgen job
execute if data storage rims:mapgen job run data remove storage rims:mapgen job
execute if data storage rims:mapgen retry[0] run schedule function rims:mapgen/retry 1t
execute unless data storage rims:mapgen retry[0] run function rims:mapgen/finish
