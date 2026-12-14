# 在箱子所在方块正上方放一枚高空烟花（+140 格，越过云层不被建筑遮挡），并打一束竖直光柱
# 位置全部取存好的 bx/by/bz（与箱子同一格），不再依赖标记实体
execute store result storage pubb:loot_fw x int 1 run scoreboard players get bx drop_info
execute store result storage pubb:loot_fw y int 1 run scoreboard players get by drop_info
execute store result storage pubb:loot_fw z int 1 run scoreboard players get bz drop_info
function pubb:loot/firework_at with storage pubb:loot_fw
function pubb:loot/beacon_at with storage pubb:loot_fw
