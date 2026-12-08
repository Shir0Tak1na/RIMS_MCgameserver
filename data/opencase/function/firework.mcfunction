# 在箱子所在方块正上方放一枚高空烟花（+140 格，越过云层不被建筑遮挡），并打一束竖直光柱
# 位置全部取存好的 bx/by/bz（与箱子同一格），不再依赖标记实体
execute store result storage opencase:fw x int 1 run scoreboard players get bx drop_info
execute store result storage opencase:fw y int 1 run scoreboard players get by drop_info
execute store result storage opencase:fw z int 1 run scoreboard players get bz drop_info
function opencase:firework_at with storage opencase:fw
function opencase:beacon_at with storage opencase:fw
