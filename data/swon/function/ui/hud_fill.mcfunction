# 把当前 active 列表写进侧栏：条目名 = 灾名，分数 = 等级
execute store result score #hud_n swon_tmp run data get storage swon:runtime active
scoreboard players set #hud_i swon_tmp 0
function swon:ui/hud_fill_loop
