# 只读检查当前注册表：向全服显示模块数量和总权重。
function fbo:mapgen/modules
tellraw @a [{"text":"[FBO MapGen] ","color":"light_purple","bold":true},{"text":"已注册 ","color":"gray"},{"score":{"name":"#mg_count","objective":"fbo_mapgen"},"color":"aqua"},{"text":" 个整图模块，总权重 ","color":"gray"},{"score":{"name":"#mg_total","objective":"fbo_mapgen"},"color":"aqua"},{"text":"。","color":"gray"}]
