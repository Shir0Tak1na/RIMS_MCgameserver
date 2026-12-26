# Duel 地图池注册表（双池分离）：
#   pool_arena（池 1）：Classic / BuildUHC / Archer 共用
#   pool_sumo （池 2）：Sumo 专用
# 新增地图：只需在对应池中追加一条 {id:<唯一编号>,name:"<地图名>"}，并登记到 #duel:map/* 标签即可。
data modify storage duel:maps pool_arena set value [{id:1,name:"基础竞技场"},{id:3,name:"river1"}]
data modify storage duel:maps pool_sumo set value [{id:2,name:"八角悬浮台"},{id:4,name:"cake"}]
