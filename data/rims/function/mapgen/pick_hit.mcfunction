# 命中：保存完整模块记录，导出 tpl/y 给 place 宏
scoreboard players set #hit mapgen 1
data modify storage rims:mapgen sel set from storage rims:mapgen queue[0]
execute store result storage rims:mapgen args.y int 1 run data get storage rims:mapgen sel.y
data modify storage rims:mapgen args.tpl set from storage rims:mapgen sel.tpl
