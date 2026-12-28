# 地图模板（ID 999 占位）：@s 刚淘汰并已切旁观，在 fbo:arena 内调用。
# 把 @s 送到适合观看本图的位置；示例是从擂台上空向下看，请按地图实际高度替换。
execute unless score #map fbo_tmp matches 999 run return 0
tp @s 0.5 72 0.5 0 90
