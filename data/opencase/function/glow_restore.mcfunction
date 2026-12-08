# 兜底：cp_glow 被误杀时按箱子坐标补回
execute store result storage opencase:glow x int 1 run scoreboard players get bx drop_info
execute store result storage opencase:glow y int 1 run scoreboard players get by drop_info
execute store result storage opencase:glow z int 1 run scoreboard players get bz drop_info
function opencase:glow_summon with storage opencase:glow
