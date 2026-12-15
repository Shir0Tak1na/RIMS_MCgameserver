# （macro）把当前这一轮分数整理成一份展示参数，写进 trace:data $(p)
# 用法：data modify storage trace:data b set value {p:"h"}  → function trace:build with storage trace:data b
$data modify storage trace:data save set value {p:"$(p)"}
# 先刷新玩法上下文（伤害类型文案），再拆数字、落盘
data modify storage trace:data q set value {cause_store:"trace:data",cause_path:"cause"}
data modify storage trace:data q set from storage trace:data cfg.cause
function trace:cause with storage trace:data q
function trace:fmt
function trace:save with storage trace:data save
function trace:meta with storage trace:data save
