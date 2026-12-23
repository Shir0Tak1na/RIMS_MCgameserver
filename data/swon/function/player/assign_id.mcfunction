# 逐个发号：一条命令里「先 +1 再赋值」，一次遍历完成
# （写成「先遍历一遍 +=1，再遍历一遍赋值」会让所有人都拿到总数，追溯就全串位了）
scoreboard players add #next swon_id 1
scoreboard players operation @s trace_id = #next swon_id
# 灭绝的 item_used/item_consumed 用 @s swon_id 当 extinction_items 的键；
# 此前只写了 trace_id，#next swon_id 只是计数器，玩家身上的 swon_id 永远没有分数，
# scoreboard players get @s swon_id 失败 → $(id) 缺参 → 灭绝整条链不生效。
scoreboard players operation @s swon_id = #next swon_id
