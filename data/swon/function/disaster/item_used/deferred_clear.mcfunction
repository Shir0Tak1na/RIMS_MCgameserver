# 由 extinction/tick 在开始使用 60t 后调用：清掉当时记录的同名物品
scoreboard players set @s swon_ext_use 0
data modify storage swon:runtime used_item set value {}
execute store result storage swon:runtime used_item.id int 1 run scoreboard players get @s swon_id
function swon:disaster/item_used/clear_consumed with storage swon:runtime used_item
