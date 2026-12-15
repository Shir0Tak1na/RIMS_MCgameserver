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
