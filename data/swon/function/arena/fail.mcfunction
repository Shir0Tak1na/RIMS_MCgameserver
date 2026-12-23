# 建图失败：有模块没放上（模板缺失 / 区块没加载）——不宣布就绪，也不开局
scoreboard players set #map_ready swon_map 0
scoreboard players set #map_dirty swon_map 1
tellraw @a [{"text":"[天弃之子] 场地图重建失败：只放上 ","color":"red"},{"score":{"name":"mg_ok","objective":"swon_map"}},{"text":" / 25 个模块，本局不会自动开始。检查结构模板后用 /function swon:arena/build 重试。","color":"red"}]
execute in swon:arena run forceload remove 0 0 239 239
