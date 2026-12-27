# 可选：需要逐 tick 地图逻辑时，把 "pit:maps/<你的地图>/tick" 加入 data/pit/tags/function/map/tick.json。
# 核心每 tick 在 pit:arena 内调用该标签；要操作玩家请自行 execute as @a[tag=pit_player,...]，不要自建 schedule 循环。
execute unless score #map pit_tmp matches 999 run return 0
