# 命中：保存完整模块记录，导出 tpl/y 给 place 宏
scoreboard players set #hit mapgen 1
data modify storage pubb:mapgen sel set from storage pubb:mapgen queue[0]
execute store result storage pubb:mapgen args.y int 1 run data get storage pubb:mapgen sel.y
data modify storage pubb:mapgen args.tpl set from storage pubb:mapgen sel.tpl
