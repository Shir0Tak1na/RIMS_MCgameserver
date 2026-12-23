# 递归求和入口：把 sumq 的 w 累加到 #mg_total（sumq 会被清空）
execute if data storage swon:arena sumq[0] run function swon:arena/sum_one
