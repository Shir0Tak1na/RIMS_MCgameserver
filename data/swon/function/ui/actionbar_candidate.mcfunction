# 先用索引取出完整灾害，再把 name/lvl 交给显示函数展开
$data modify storage swon:ui ab set from storage swon:runtime active[$(index)]
execute unless data storage swon:ui ab.ab_hit run data modify storage swon:ui ab.ab_hit set value 0
execute if data storage swon:ui ab{ab_hit:1} run return 0
scoreboard players set #ab_found swon_tmp 1
function swon:ui/actionbar_show with storage swon:ui ab
