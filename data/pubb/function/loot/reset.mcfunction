# 先停掉还在跑的计时链，否则删掉计分板后它们还会继续触发报错
schedule clear pubb:loot/awarenotice
schedule clear pubb:loot/carepackage/drop
schedule clear pubb:loot/carepackage/place_at
schedule clear pubb:loot/carepackage/ensure
schedule clear pubb:loot/carepackage/glow
schedule clear pubb:loot/carepackage/glow_end
# 清掉本局的空投标记
function pubb:loot/killout
execute in pubb:arena run kill @e[tag=cp_glow]
# 计分板不存在（从未空投过）就直接收尾，避免刷 Unknown objective 报错
execute unless score #objdrop drop_info matches 1 if data storage rims:ui stack[0] run function rims:ui/sidebar/sync
execute unless score #objdrop drop_info matches 1 unless data storage rims:ui stack[0] if score state rims_game matches 1..7 run function rims:ui/sidebar/sync
execute unless score #objdrop drop_info matches 1 run return 0
# 清空本局数值；每次 reset 之后必须把 #objdrop 标记写回去，
# 否则下一次 reset 会误判"计分板不存在"提前 return，cp_busy 永远停在 1、之后再也投不出空投
scoreboard players reset * drop_info
scoreboard players set #objdrop drop_info 1
# 互斥标记归零：下一次空投可以正常发起（必须在 reset * 之后，否则会被一起清掉）
scoreboard players set cp_busy drop_info 0
scoreboard players set cp_placed drop_info 0
# 侧边栏被 drop_info 顶掉过且对局/栈仍活跃时经 rims:ui/sidebar/sync 同步；空闲且栈空不误清服主手动侧栏
execute if data storage rims:ui stack[0] run function rims:ui/sidebar/sync
execute unless data storage rims:ui stack[0] if score state rims_game matches 1..7 run function rims:ui/sidebar/sync
