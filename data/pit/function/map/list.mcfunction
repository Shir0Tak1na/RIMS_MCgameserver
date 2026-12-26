# /function pit:map/list：列出已注册地图（调用 #pit:map/info 标签）。无需管理员；只读配置与说明。
function pit:load
tellraw @s [{"text":"[天坑] ","color":"gold","bold":true},{"text":"已启用地图：","color":"white"}]
function #pit:map/info
tellraw @s [{"text":"当前配置编号：","color":"gray"},{"score":{"name":"map","objective":"pit_cfg"}},{"text":"　空闲时用 ","color":"gray"},{"text":"/scoreboard players set map pit_cfg <编号>","color":"gold"},{"text":" 选择，发车前用 ","color":"gray"},{"text":"/function pit:status","color":"gold"},{"text":" 查看结果。","color":"gray"}]
tellraw @s [{"text":"新增地图的方法见 docs/天坑地图接口.md；复制模板并注册标签后不需要改核心流程。","color":"dark_gray"}]
