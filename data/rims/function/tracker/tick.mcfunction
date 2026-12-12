# 只让掉在地上的指针随机旋转；不再每 tick 更新持有者的目标
execute as @e[type=item] run function rims:tracker/dropped
