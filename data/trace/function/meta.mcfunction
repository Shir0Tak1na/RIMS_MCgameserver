# （macro）把 pid / 武器名 / 抗性文案 / 伤害类型 / 差额符号写进 trace:data $(p)
$execute store result storage trace:data $(p).pa int 1 run scoreboard players get #pa trace_vals
$execute store result storage trace:data $(p).pb int 1 run scoreboard players get #pb trace_vals
$execute store result storage trace:data $(p).b2an int 1 run scoreboard players get #b2an trace_vals
$execute store result storage trace:data $(p).a2bn int 1 run scoreboard players get #a2bn trace_vals
$data modify storage trace:data $(p).dsg set value "+"
$execute if score #dsg_neg trace_vals matches 1 run data modify storage trace:data $(p).dsg set value "-"
$data modify storage trace:data $(p).wp set value "空手"
$data modify storage trace:data $(p).wp set from storage trace:data ctx.weapon
$data modify storage trace:data $(p).rs set value "无"
$data modify storage trace:data $(p).rs set from storage trace:data ctx.rs
$data modify storage trace:data $(p).kind set value "未知"
$data modify storage trace:data $(p).kind set from storage trace:data ctx.kind
$data modify storage trace:data $(p).cause set value "未知"
$data modify storage trace:data $(p).cause set from storage trace:data ctx.cause
$data modify storage trace:data $(p).ench1 set value ""
$data modify storage trace:data $(p).ench1 set from storage trace:data ctx.ench1
$data modify storage trace:data $(p).ench2 set value ""
$data modify storage trace:data $(p).ench2 set from storage trace:data ctx.ench2
$data modify storage trace:data $(p).ench3 set value ""
$data modify storage trace:data $(p).ench3 set from storage trace:data ctx.ench3
# 快照内的「这一项存不存在」标记：延迟展示（/trigger 2、环境淘汰）不能读实时分，
# 否则任意一次后续伤害都会改掉行显隐，出现「数字是这一击、行是下一击」
$data remove storage trace:data $(p).fw
$execute if score #wep trace_vals matches 1.. run data modify storage trace:data $(p).fw set value 1b
$data remove storage trace:data $(p).fing
$execute if score #ing trace_vals matches 1.. run data modify storage trace:data $(p).fing set value 1b
$data remove storage trace:data $(p).ffli
$execute if score #fli trace_vals matches 1.. run data modify storage trace:data $(p).ffli set value 1b
$data remove storage trace:data $(p).fstr
$execute if score #str trace_vals matches 1.. run data modify storage trace:data $(p).fstr set value 1b
$data remove storage trace:data $(p).foth
$execute if score #oth trace_vals matches 1.. run data modify storage trace:data $(p).foth set value 1b
$data remove storage trace:data $(p).ften1
$execute if score #en1 trace_vals matches 1 run data modify storage trace:data $(p).ften1 set value 1b
$data remove storage trace:data $(p).ften2
$execute if score #en2 trace_vals matches 1 run data modify storage trace:data $(p).ften2 set value 1b
$data remove storage trace:data $(p).ften3
$execute if score #en3 trace_vals matches 1 run data modify storage trace:data $(p).ften3 set value 1b
$data remove storage trace:data $(p).ftou
$execute if score #tou trace_vals matches 1.. run data modify storage trace:data $(p).ftou set value 1b
$data remove storage trace:data $(p).fres
$execute if score #reslv trace_vals matches 1.. run data modify storage trace:data $(p).fres set value 1b
$data remove storage trace:data $(p).fabs
$execute if score #abs trace_vals matches 1.. run data modify storage trace:data $(p).fabs set value 1b
# 有没有攻击者 / 抗性百分比是否真的折算了：环境淘汰要按快照走分支
$data remove storage trace:data $(p).fpa
$execute if score #pa trace_vals matches 1.. run data modify storage trace:data $(p).fpa set value 1b
$data remove storage trace:data $(p).fb
$execute if score #pct trace_vals matches 1..999 run data modify storage trace:data $(p).fb set value 1b
