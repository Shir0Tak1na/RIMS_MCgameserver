# 清掉上一轮写进侧栏的灾害条目
execute unless data storage swon:ui shown[0] run return 0
data modify storage swon:ui one set value {name:"x"}
data modify storage swon:ui one.name set from storage swon:ui shown[0]
function swon:ui/hud_reset_one with storage swon:ui one
data remove storage swon:ui shown[0]
function swon:ui/hud_reset
