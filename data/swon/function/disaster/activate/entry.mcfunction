# 取一条计划：补 name/lvl 后交给 activate/current（生效 / 去重 / 入栈都在那边）
$data modify storage swon:runtime current set from storage swon:runtime plan.entries[$(index)]
function swon:disaster/activate/prepare
function swon:disaster/activate/current with storage swon:runtime current
