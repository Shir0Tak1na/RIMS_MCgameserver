# 宏：把 mapgen 游标抬到模块高度 $(y)（x/z 保持不变），供室内物资点按模板局部 y 相对生成
$execute as @e[type=armor_stand,tag=mapgen_cursor,limit=1] at @s run tp @s ~ $(y) ~
