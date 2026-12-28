# 地图接口（classic49，ID 0）：淘汰后把 @s（已切旁观）送到默认擂台中心上空。
# 调用上下文：已在 fbo:arena，@s 为刚淘汰的玩家。
execute unless score #map fbo_tmp matches 0 run return 0
tp @s 0.5 80 0.5 0 90
