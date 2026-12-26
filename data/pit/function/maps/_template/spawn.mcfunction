# spawn：核心在 pit:arena 内、以单个玩家为 @s 调用（入场、重生、越界拉回共用）。
# 把玩家放到安全落点，并按需设置出生点/朝向；不要清背包、改模式、加效果或改通用计分板。
execute unless score #map pit_tmp matches 999 run return 0
tp @s 0.5 1 0.5 0 0
spawnpoint @s 0 1 0
