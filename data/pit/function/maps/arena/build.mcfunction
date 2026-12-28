# 经典天坑建造：在 pit:arena 内、管理区已清空为空气之后调用。只建方块并报告成功；清场、边界、传送由核心统一负责。
execute unless score #map pit_tmp matches 1 run return 0
function pit:arena/build
scoreboard players set #build_ok pit_tmp 1
return 1
