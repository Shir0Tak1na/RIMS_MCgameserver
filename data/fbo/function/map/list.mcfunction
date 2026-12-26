# 列出已注册地图。无需是管理员；只读配置并调用每张图的 info（#fbo:map/info 标签）。
# 新地图需把 maps/<slug>/info 注册到 data/fbo/tags/function/map/info.json 才会出现在这里。
function fbo:load
tellraw @s [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"已启用地图（当前仅 1=mapgen，随机抽取场地）：","color":"white"}]
function #fbo:map/info
tellraw @s [{"text":"当前配置编号：","color":"gray"},{"score":{"name":"map","objective":"fbo_cfg"},"color":"yellow"},{"text":"　空闲时用 ","color":"gray"},{"text":"/scoreboard players set map fbo_cfg <编号>","color":"gold"},{"text":" 选择，发车前用 ","color":"gray"},{"text":"/function fbo:status","color":"gold"},{"text":" 查看结果。","color":"gray"}]
tellraw @s [{"text":"新增地图的方法见 docs/FBO_地图接口.md；复制模板并注册后不需要改核心流程。","color":"dark_gray"}]
