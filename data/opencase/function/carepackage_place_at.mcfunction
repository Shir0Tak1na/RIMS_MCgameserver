# 把箱子放到存好的 bx/by/bz 方块坐标上（不再依赖标记实体的 Pos，避免 marker 落地误差导致箱子和光柱错位）
# 坐标没算出来（bx/by/bz 未初始化）就不要调用宏，否则会因缺少 $(x) 参数而整条失败
execute unless score bx drop_info matches -3000..3000 run return 0
execute unless score bz drop_info matches -3000..3000 run return 0
execute store result storage opencase:place x int 1 run scoreboard players get bx drop_info
execute store result storage opencase:place y int 1 run scoreboard players get by drop_info
execute store result storage opencase:place z int 1 run scoreboard players get bz drop_info
function opencase:carepackage_place with storage opencase:place
