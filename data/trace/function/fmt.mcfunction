# 出面板前把每个数值拆成整数段/小数段（tellraw 只能读分数，不能读 storage）
# 两组：普通量是 ×1000（fmt1），百分比是「百分比×10」（fmt10，87.5% → 875）
# 差额带符号：先把负值翻成正数记 #dsg_neg，符号在 meta 里写成字符串
scoreboard players set #dsg_neg trace_vals 0
execute if score #dif trace_vals matches ..-1 run scoreboard players set #dsg_neg trace_vals 1
execute if score #dsg_neg trace_vals matches 1 run scoreboard players operation #dif trace_vals *= #cm1 trace_vals
data modify storage trace:data put set value {k:"dmg"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"exp"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"eff"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"atk"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"bas"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"wep"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"ing"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"str"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"oth"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"arm"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"tou"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"abs"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"prd"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"dif"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"raw"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"kdm"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"b2a"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"a2b"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"out"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"nin"}
function trace:fmt1 with storage trace:data put
data modify storage trace:data put set value {k:"red"}
function trace:fmt10 with storage trace:data put
data modify storage trace:data put set value {k:"pct"}
function trace:fmt10 with storage trace:data put
data modify storage trace:data put set value {k:"flp"}
function trace:fmt10 with storage trace:data put
