# 兼容旧命令的别名：正式发车由 game/start 调用地图接口 #fbo:map/build。
# 要求当前已在 fbo:arena，且 #map 已是解析后的有效编号。新地图不需要改本文件。
execute unless score #map fbo_tmp matches 0..999 run return 0
function #fbo:map/build
