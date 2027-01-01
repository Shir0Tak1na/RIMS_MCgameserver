# ===== 天坑地图模板（编号 999 占位，未注册、不参与发车）=====
# 复制整个 maps/_template 目录为 maps/<你的地图名>，把 999 换成未占用编号（1 已被经典天坑占用），
# 再把 meta/build/spawn/info（以及可选的 tick/cleanup）注册进 data/pit/tags/function/map/*.json。
# 天坑管理区固定 x/z=-57..57、y=-16..80；发车前核心会全部清空为空气，每张图都从干净场地开始建造。
# meta：建场前由 #pit:map/meta 调用；只写计分板，不操作世界。必须置 #map_ok=1；
# 可选设 #min_y / #max_y（地图范围元数据，需在 -64..319 内且跨度 1..383，非法值会退回 -11..79）；核心不据此拦人或拉回。
execute unless score #map pit_tmp matches 999 run return 0
scoreboard players set #map_ok pit_tmp 1
scoreboard players set #min_y pit_tmp -2
scoreboard players set #max_y pit_tmp 31
