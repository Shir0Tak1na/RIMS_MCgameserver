# 两步走：index 从 loop 取；id 必须绑定 current 才能展开（原来同一个宏既用 index 又用 id，id 缺参 → 整条调用失败，所有事件都不 tick）
$data modify storage swon:runtime current set from storage swon:runtime active[$(index)]
# 伤害追溯在事件 tick 内同步触发，借此识别真正由当前灾害造成的伤害
scoreboard players set #event_running swon_tmp 1
function swon:disaster/tick_entry_go with storage swon:runtime current
# 立即结算本事件 tick 产生的待处理伤害：trace:flush → trace:hit 会用刚才写入的本事件 cause
# （trace:tick 下 tick 才 flush，期间会被后续 add/clause 的 cause 覆盖，导致全部算到最后一条）
execute as @a[tag=trace_on] run function trace:flush
scoreboard players set #event_running swon_tmp 0