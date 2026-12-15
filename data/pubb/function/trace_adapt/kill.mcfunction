# （macro，参数 = trace:data k）PUBB 淘汰公示：通用块 + 一行剩余人数
scoreboard players operation #remain rims_kf = alive rims_game
scoreboard players remove #remain rims_kf 1
execute if score #remain rims_kf matches ..-1 run scoreboard players set #remain rims_kf 0
tellraw @a {"text":"┌──── 淘汰信息 ────","color":"gold","bold":true}
$tellraw @a [{"text":"│ ","color":"gray"},{"selector":"@s","color":"#ff8080"},{"text":" 被 ","color":"gray"},{"selector":"@a[scores={trace_id=$(pa)},limit=1]","color":"#7fd4ff"},{"text":" 淘汰","color":"gray"}]
$tellraw @a [{"text":"│ 武器 ","color":"gray"},{"text":"$(wp)","color":"aqua"},{"text":" · 致死一击 ","color":"gray"},{"text":"$(kdmi).$(kdmt)","color":"red"},{"text":"（本应 ","color":"gray"},{"text":"$(expi).$(expt)","color":"#b8b8b8"},{"text":" 的 ","color":"gray"},{"text":"$(pcti).$(pctt)%","color":"yellow"},{"text":"）","color":"gray"}]
$tellraw @a [{"text":"│ 攻击：基础 ","color":"gray"},{"text":"$(basi).$(bast)","color":"#b8b8b8"},{"text":" → 有效 ","color":"gray"},{"text":"$(effi).$(efft)","color":"yellow"}]
$execute if score #wep trace_vals matches 1.. run tellraw @a [{"text":"│ 　　","color":"gray"},{"text":"$(wp) $(wepi).$(wept)","color":"#b8b8b8"}]
$execute if score #ing trace_vals matches 1.. run tellraw @a [{"text":"│ 　　","color":"gray"},{"text":"锭剑 $(ingi).$(ingt)","color":"#b8b8b8"}]
$execute if score #fli trace_vals matches 1.. run tellraw @a [{"text":"│ 　　","color":"gray"},{"text":"异色燧石 +$(flpi).$(flpt)%（乘算）","color":"#b8b8b8"}]
$execute if score #str trace_vals matches 1.. run tellraw @a [{"text":"│ 　　","color":"gray"},{"text":"力量 $(stri).$(strt)","color":"#b8b8b8"}]
$execute if score #oth trace_vals matches 1.. run tellraw @a [{"text":"│ 　　","color":"gray"},{"text":"其他 $(othi).$(otht)","color":"#b8b8b8"}]
$execute if score #en1 trace_vals matches 1 run tellraw @a [{"text":"│ 　　","color":"gray"},{"text":"$(ench1)","color":"#b8b8b8"}]
$execute if score #en2 trace_vals matches 1 run tellraw @a [{"text":"│ 　　","color":"gray"},{"text":"$(ench2)","color":"#b8b8b8"}]
$execute if score #en3 trace_vals matches 1 run tellraw @a [{"text":"│ 　　","color":"gray"},{"text":"$(ench3)","color":"#b8b8b8"}]
$tellraw @a [{"text":"│ 防御：护甲 ","color":"gray"},{"text":"$(armi).$(armt)","color":"#b8b8b8"},{"text":"（减伤 ","color":"gray"},{"text":"$(redi).$(redt)%","color":"#b8b8b8"},{"text":"）","color":"gray"}]
$execute if score #tou trace_vals matches 1.. run tellraw @a [{"text":"│ 　　","color":"gray"},{"text":"韧性 $(toui).$(tout)","color":"#b8b8b8"}]
$execute if score #reslv trace_vals matches 1.. run tellraw @a [{"text":"│ 　　","color":"gray"},{"text":"抗性提升 $(rs)","color":"#b8b8b8"}]
$execute if score #abs trace_vals matches 1.. run tellraw @a [{"text":"│ 　　","color":"gray"},{"text":"吸收 $(absi).$(abst)","color":"#b8b8b8"}]
$tellraw @a [{"text":"│ 推演：按护甲与抗性折算后 预计 ","color":"gray"},{"text":"$(prdi).$(prdt)","color":"yellow"},{"text":"，实测 ","color":"gray"},{"text":"$(dmgi).$(dmgt)","color":"red"},{"text":"（差 $(dsg)$(difi).$(dift)）","color":"aqua"}]
$tellraw @a [{"text":"│ ","color":"gray"},{"selector":"@a[scores={trace_id=$(pa)},limit=1]","color":"#7fd4ff"},{"text":" 对 ","color":"gray"},{"selector":"@a[scores={trace_id=$(pb)},limit=1]","color":"#ff8080"},{"text":"：","color":"gray"},{"text":"$(b2ai).$(b2at)","color":"green"},{"text":"（","color":"gray"},{"score":{"name":"#b2an","objective":"trace_vals"}},{"text":" 击）","color":"gray"}]
$tellraw @a [{"text":"│ ","color":"gray"},{"selector":"@a[scores={trace_id=$(pb)},limit=1]","color":"#ff8080"},{"text":" 对 ","color":"gray"},{"selector":"@a[scores={trace_id=$(pa)},limit=1]","color":"#7fd4ff"},{"text":"：","color":"gray"},{"text":"$(a2bi).$(a2bt)","color":"red"},{"text":"（","color":"gray"},{"score":{"name":"#a2bn","objective":"trace_vals"}},{"text":" 击）","color":"gray"}]
tellraw @a [{"text":"│ 剩余：","color":"gray"},{"score":{"name":"#remain","objective":"rims_kf"}},{"text":" 人","color":"gray"}]
tellraw @a {"text":"└────────────────","color":"gold","bold":true}
