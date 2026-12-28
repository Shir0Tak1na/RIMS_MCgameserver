# 地图接口：把每个存活玩家（@s）交给当前地图的 spawn 钩子，按 fbo_slot 送入八个出生点。
# spawn 钩子收到的是已在 fbo:arena 内的单个玩家；具体坐标由地图模块维护。
execute as @a[tag=fbo_alive] in fbo:arena run function #fbo:map/spawn
