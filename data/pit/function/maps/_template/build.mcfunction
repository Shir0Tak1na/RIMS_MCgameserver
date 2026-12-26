# build：在 pit:arena 内、管理区已清空为空气之后调用。只建造你的地图；不要清场、不要 tp 玩家、不要改通用计分板/配置。
# 下面 17×17 石台（顶面 y=0、玩家站 y=1）只是最小可运行示例，请替换；全部方块必须落在管理区 x/z=-57..57、y=-16..80。
execute unless score #map pit_tmp matches 999 run return 0
fill -8 0 -8 8 0 8 minecraft:stone
fill -8 1 -8 8 8 8 minecraft:air
scoreboard players set #build_ok pit_tmp 1
return 1
