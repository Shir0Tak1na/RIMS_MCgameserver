# 递归求和入口：把 sumq 的 w 累加到 #mg_total（sumq 会被清空）
execute if data storage pubb:mapgen sumq[0] run function pubb:mapgen/sum_one
