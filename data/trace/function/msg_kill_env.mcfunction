# （macro，参数 = trace:data k）没有击杀者的通用淘汰块：只报死因与致死一击
# 与 msg_kill 的区别：不出现「被 X 淘汰」，也不展示攻击侧拆解（那时没有攻击者，全是 0）
tellraw @a {"text":"┌──── 淘汰信息 ────","color":"gold","bold":true}
$tellraw @a [{"text":"│ ","color":"gray"},{"selector":"@s","color":"#ff8080"},{"text":" 死于 ","color":"gray"},{"text":"$(kind)","color":"yellow"},{"text":"（","color":"dark_gray"},{"text":"$(cause)","color":"gray"},{"text":"）","color":"dark_gray"}]
$execute if score #exp trace_vals matches 1.. run tellraw @a [{"text":"│ 致死一击 ","color":"gray"},{"text":"$(kdmi).$(kdmt)","color":"red"},{"text":"（本应 ","color":"gray"},{"text":"$(expi).$(expt)","color":"#b8b8b8"},{"text":" 的 ","color":"gray"},{"text":"$(pcti).$(pctt)%","color":"yellow"},{"text":"）","color":"gray"}]
$execute if score #exp trace_vals matches ..0 run tellraw @a [{"text":"│ 致死一击 ","color":"gray"},{"text":"$(kdmi).$(kdmt)","color":"red"}]
$tellraw @a [{"text":"│ 防御：护甲 ","color":"gray"},{"text":"$(armi).$(armt)","color":"#b8b8b8"},{"text":"（减伤 ","color":"gray"},{"text":"$(redi).$(redt)%","color":"#b8b8b8"},{"text":"）","color":"gray"}]
tellraw @a {"text":"└────────────────","color":"gold","bold":true}
