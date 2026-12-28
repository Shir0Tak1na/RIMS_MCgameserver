# FBO MapGen | 重新读取注册表、按权重抽取并构建一张整图。调用者需先清场（game/start 已做）。
# 生成器始终在 fbo:arena 执行；不保存上局选择，也不修改地图编号、模式或游戏状态。
scoreboard players set #wipe_done fbo_tmp 0
data remove storage fbo:mapgen sel
data remove storage fbo:mapgen queue
data remove storage fbo:mapgen args
function fbo:mapgen/modules
scoreboard players set #mg_built fbo_mapgen 0
execute unless score #mg_total fbo_mapgen matches 1.. run tellraw @a [{"text":"[FBO MapGen] ","color":"red","bold":true},{"text":"注册表为空或总权重为 0，已中止；未放置任何模块。","color":"red"}]
execute unless score #mg_total fbo_mapgen matches 1.. run return 0
function fbo:mapgen/pick
execute unless data storage fbo:mapgen sel.id run tellraw @a [{"text":"[FBO MapGen] ","color":"red","bold":true},{"text":"加权抽取失败，已中止。","color":"red"}]
execute unless data storage fbo:mapgen sel.id run return 0
execute unless data storage fbo:mapgen sel.fn run tellraw @a [{"text":"[FBO MapGen] ","color":"red","bold":true},{"text":"选中模块缺少 fn 字段，已中止。","color":"red"}]
execute unless data storage fbo:mapgen sel.fn run return 0
# 宏展开必须随带参调用发生。fn 在抽取完成后才确定，所以复制到 args 再交给专用的宏函数。
data modify storage fbo:mapgen args.fn set from storage fbo:mapgen sel.fn
execute store result score #mg_built fbo_mapgen run function fbo:mapgen/build_selected with storage fbo:mapgen args
execute unless score #mg_built fbo_mapgen matches 1.. run tellraw @a [{"text":"[FBO MapGen] ","color":"red","bold":true},{"text":"场地模块建造失败（函数缺失或返回失败）：","color":"red"},{"nbt":"sel.fn","storage":"fbo:mapgen","color":"yellow"}]
execute unless score #mg_built fbo_mapgen matches 1.. run return 0
tellraw @a [{"text":"[FBO MapGen] ","color":"light_purple","bold":true},{"text":"本局场地模块：","color":"gray"},{"nbt":"sel.name","storage":"fbo:mapgen","color":"gold"}]
return 1
