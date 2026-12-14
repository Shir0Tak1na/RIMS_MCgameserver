# 宏：以模块原点为基准执行注册表里声明的室内点位函数
# 不再依赖 mapgen_cursor 实体，坐标直接来自 job
$execute positioned $(x) $(y) $(z) run function $(indoor)
