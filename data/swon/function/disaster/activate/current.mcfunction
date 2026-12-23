# 事件生效前一刻：写伤害追溯原因（trace_adapt/load 把 cfg.cause 指到 swon:trace cause）
# 先判断是否已在场：已生效的事件不再重复播报 / 入栈
$execute if data storage swon:runtime active[{id:"$(id)"}] run return 0
$data modify storage swon:trace cause set value "$(name) $(lvl)"
$data modify storage swon:trace env set value "$(name) $(lvl)"
# 生效标题进队列，由 ui/title_pump 每 40 tick 弹一条（主刑红 / 附加刑金 / 条款黄）
data modify storage swon:ui titles append from storage swon:runtime current
# 聊天框简报：这条灾害干什么用的（每个 id 一个文件，便于单独改文案）
$function swon:disaster/brief/$(id)
execute if score #title_on swon_tmp matches 0 run schedule function swon:ui/title_pump 1t
execute if score #title_on swon_tmp matches 0 run scoreboard players set #title_on swon_tmp 1
$function swon:disaster/events/$(id)/start with storage swon:runtime current
data modify storage swon:runtime active append from storage swon:runtime current
function swon:disaster/event/reconcile_world
