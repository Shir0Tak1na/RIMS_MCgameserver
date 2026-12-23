advancement revoke @s only swon:player/used_item
execute unless score #state swon_state matches 1..4 run return 0
execute unless entity @s[tag=swon_alive] run return 0
execute unless data storage swon:runtime active[{id:"clause/extinction"}] run return 0
execute at @s unless dimension swon:arena run return 0
# using_item 只「记录」，不在这里 clear：
#   食物/药水要等 consume_item 触发（否则吃一半就被清掉）；
#   弓/弩/投掷物等没有 consume 事件的，由 extinction/tick 的 60t 延迟兜底。
# 主手优先，主手为空再用副手（避免再依赖可能不认的 * 谓词）
data modify storage swon:runtime used_item set value {}
data modify storage swon:runtime used_item.item set from entity @s SelectedItem.id
execute unless data storage swon:runtime used_item.item run data modify storage swon:runtime used_item.item set from entity @s Inventory[{Slot:-106b}].id
execute unless data storage swon:runtime used_item.item run return 0
execute unless data storage swon:runtime extinction_items run data modify storage swon:runtime extinction_items set value {}
execute store result storage swon:runtime used_item.id int 1 run scoreboard players get @s swon_id
function swon:disaster/item_used/remember with storage swon:runtime used_item
# 只在 0 时起步：using_item 用弓/望远镜时会每 tick 触发，不能把延迟计时一直重置成 1
execute if score @s swon_ext_use matches 0 run scoreboard players set @s swon_ext_use 1
