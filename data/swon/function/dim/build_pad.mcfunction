# 临时落脚台（开发脚手架，不是场地设计）：场地中心 (119.5,119.5) 附近铺 16×16 一层石台，顶面 y=62，玩家站 y=63。
# 真场地图铺进 swon:arena 之后本函数不再需要；它只保证「发车之后有人站得住」，不会被虚空吞掉。
# fill 只替换空气：中心已经有场地图时不会把石头糊到人家地基上。
# 用 #pad 记一次：铺成功才置 1（要重铺：/scoreboard players set #pad swon_tmp 0）。
# 先 forceload 再 fill：execute in <dim> run fill 不会自动加载区块，区块没加载会直接报 not loaded。
# forceload 只留 1 个区块（112..126 落在同一个 chunk），不掉 TPS，也让人不在场地时仍能判断落点。
execute if score #pad swon_tmp matches 1 run return 0
# 已经有真场地图（PUBB 模块铺出来的）就别再糊石头
execute if score #map_ready swon_map matches 1 run return 0
execute in swon:arena run forceload add 112 112 127 127
execute in swon:arena run fill 112 62 112 127 62 127 minecraft:stone replace minecraft:air
scoreboard players set #pad swon_tmp 1
