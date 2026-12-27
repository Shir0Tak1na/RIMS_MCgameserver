# 经典天坑出生/重生：由核心在 pit:arena 内、以单个玩家为 @s 调用（入场、重生、越界拉回共用）。
execute unless score #map pit_tmp matches 1 run return 0
tp @s 0 -9 0
spreadplayers 0 0 4 18 false @s
# spawnpoint 的维度跟随命令源；本钩子由核心在 pit:arena 内调用，因此出生点落在该维度。
spawnpoint @s 0 -9 0
