# ===== FBO 地图模板（不注册、不参与运行）=====
# 复制整个 maps/_template 目录为 maps/<你的地图名>，并把下面所有 999 替换成你选用的未占用编号。
# meta：发车时由 #fbo:map/meta 调用。只有 active #map 等于你的编号才执行。
# 必须：设 #map_ok=1；设 #fall_y（玩家 Y ≤ 此值即落台/淘汰；支持负数）。
execute unless score #map fbo_tmp matches 999 run return 0
scoreboard players set #map_ok fbo_tmp 1
scoreboard players set #fall_y fbo_tmp 60
