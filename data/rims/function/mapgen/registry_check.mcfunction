# 手动自检： /function rims:mapgen/registry_check
# 重新加载注册表并打印总权重（正常应等于各模块 w 之和）
function rims:mapgen/modules
tellraw @a [{"text":"[MapGen] 模块注册表已加载，总权重 = ","color":"gold"},{"score":{"name":"#mg_total","objective":"mapgen"},"color":"yellow"},{"text":"（概率 = w / 总权重）","color":"gray"}]
