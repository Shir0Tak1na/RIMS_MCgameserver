# （macro，参数 = storage trace:data me）自己的加成明细
tellraw @s {"text":"════ 伤害追溯 · 自己 ════","color":"gold","bold":true}
$tellraw @s [{"text":"│ 武器 ","color":"gray"},{"text":"$(wp)","color":"aqua"},{"text":" · 有效攻击 ","color":"gray"},{"text":"$(effi).$(efft)","color":"yellow"}]
$tellraw @s [{"text":"│ 攻击：基础 ","color":"gray"},{"text":"$(basi).$(bast)","color":"#b8b8b8"},{"text":" → 有效 ","color":"gray"},{"text":"$(effi).$(efft)","color":"yellow"}]
$execute if score #wep trace_vals matches 1.. run tellraw @s [{"text":"│ 　　","color":"gray"},{"text":"$(wp) $(wepi).$(wept)","color":"#b8b8b8"}]
$execute if score #ing trace_vals matches 1.. run tellraw @s [{"text":"│ 　　","color":"gray"},{"text":"锭剑 $(ingi).$(ingt)","color":"#b8b8b8"}]
$execute if score #fli trace_vals matches 1.. run tellraw @s [{"text":"│ 　　","color":"gray"},{"text":"异色燧石 +$(flpi).$(flpt)%（乘算）","color":"#b8b8b8"}]
$execute if score #str trace_vals matches 1.. run tellraw @s [{"text":"│ 　　","color":"gray"},{"text":"力量 $(stri).$(strt)","color":"#b8b8b8"}]
$execute if score #oth trace_vals matches 1.. run tellraw @s [{"text":"│ 　　","color":"gray"},{"text":"其他 $(othi).$(otht)","color":"#b8b8b8"}]
$execute if score #en1 trace_vals matches 1 run tellraw @s [{"text":"│ 　　","color":"gray"},{"text":"$(ench1)","color":"#b8b8b8"}]
$execute if score #en2 trace_vals matches 1 run tellraw @s [{"text":"│ 　　","color":"gray"},{"text":"$(ench2)","color":"#b8b8b8"}]
$execute if score #en3 trace_vals matches 1 run tellraw @s [{"text":"│ 　　","color":"gray"},{"text":"$(ench3)","color":"#b8b8b8"}]
$tellraw @s [{"text":"│ 防御：护甲 ","color":"gray"},{"text":"$(armi).$(armt)","color":"#b8b8b8"},{"text":"（减伤 ","color":"gray"},{"text":"$(redi).$(redt)%","color":"#b8b8b8"},{"text":"）","color":"gray"}]
$execute if score #tou trace_vals matches 1.. run tellraw @s [{"text":"│ 　　","color":"gray"},{"text":"韧性 $(toui).$(tout)","color":"#b8b8b8"}]
$execute if score #reslv trace_vals matches 1.. run tellraw @s [{"text":"│ 　　","color":"gray"},{"text":"抗性提升 $(rs)","color":"#b8b8b8"}]
$execute if score #abs trace_vals matches 1.. run tellraw @s [{"text":"│ 　　","color":"gray"},{"text":"吸收 $(absi).$(abst)","color":"#b8b8b8"}]
$tellraw @s [{"text":"│ 本局：输出 ","color":"gray"},{"text":"$(outi).$(outt)","color":"yellow"},{"text":"、承伤 ","color":"gray"},{"text":"$(nini).$(nint)","color":"yellow"},{"text":"、命中 ","color":"gray"},{"score":{"name":"#hitn","objective":"trace_vals"}},{"text":" 次","color":"gray"}]
$tellraw @s [{"text":"│ 交锋 对手 ","color":"gray"},{"selector":"@a[scores={trace_id=$(po)},limit=1]","color":"#7fd4ff"},{"text":"：你对他 ","color":"gray"},{"text":"$(b2ai).$(b2at)","color":"green"},{"text":"（","color":"gray"},{"score":{"name":"#b2an","objective":"trace_vals"}},{"text":" 击），他对你 ","color":"gray"},{"text":"$(a2bi).$(a2bt)","color":"red"}]
tellraw @s {"text":"│ 百分比 = 实测 ÷ 本应（基础 + 武器自带）","color":"dark_gray","italic":true}
