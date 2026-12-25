# 地图模板（ID 999 占位）：build 在 fbo:arena 内、整区 wipe 之后调用。
# 只在这里建造地图；不要 tp 玩家、不要改通用计分板/配置、不要调用 start/tick。
# 所有方块必须在 x/z=-32..31、y=-64..319 内。下面 9×9 石台只是最小可运行示例，请替换。
execute unless score #map fbo_tmp matches 999 run return 0
fill -4 63 -4 4 63 4 minecraft:stone
scoreboard players set #build_ok fbo_tmp 1
return 1
