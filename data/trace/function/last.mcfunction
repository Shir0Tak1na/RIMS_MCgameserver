# （macro，参数 = storage trace:data last）最近一次伤害的完整追溯
tellraw @s {"text":"════ 伤害追溯 · 最近一次 ════","color":"gold","bold":true}
$tellraw @s [{"text":"│ ","color":"gray"},{"selector":"@a[scores={trace_id=$(pa)},limit=1]","color":"#7fd4ff"},{"text":" → ","color":"gray"},{"selector":"@a[scores={trace_id=$(pb)},limit=1]","color":"#ff8080"},{"text":"  ","color":"gray"},{"text":"$(wp)","color":"aqua"}]
$tellraw @s [{"text":"│ 实测 ","color":"gray"},{"text":"$(dmgi).$(dmgt)","color":"red"},{"text":" · 本应 ","color":"gray"},{"text":"$(expi).$(expt)","color":"#b8b8b8"},{"text":" 的 ","color":"gray"},{"text":"$(pcti).$(pctt)%","color":"yellow"}]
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
$tellraw @s [{"text":"│ 推演：按护甲与抗性折算后 预计 ","color":"gray"},{"text":"$(prdi).$(prdt)","color":"yellow"},{"text":"，实测 ","color":"gray"},{"text":"$(dmgi).$(dmgt)","color":"red"},{"text":"（差 $(dsg)$(difi).$(dift)）","color":"aqua"}]
tellraw @s {"text":"│ 百分比 = 实测 ÷ 本应（基础 + 武器自带）","color":"dark_gray","italic":true}
