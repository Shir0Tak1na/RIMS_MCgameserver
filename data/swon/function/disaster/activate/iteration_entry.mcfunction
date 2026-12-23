$execute if data storage swon:runtime active[{id:"$(id)"}] run data modify storage swon:runtime current set from storage swon:runtime iteration.parent
$execute if data storage swon:runtime active[{id:"$(id)"}] run return 0
# current 已由 iteration/start 通过标准 prepare 补齐字段
# 迭代生成的真实主刑必须写自己的追溯原因，不能沿用外层「迭代」
$data modify storage swon:trace cause set value "$(name) $(lvl)"
$data modify storage swon:trace env set value "$(name) $(lvl)"
$function swon:disaster/brief/$(id)
$function swon:disaster/events/$(id)/start with storage swon:runtime current
data modify storage swon:runtime active append from storage swon:runtime current
function swon:disaster/event/reconcile_world
data modify storage swon:runtime current set from storage swon:runtime iteration.parent
