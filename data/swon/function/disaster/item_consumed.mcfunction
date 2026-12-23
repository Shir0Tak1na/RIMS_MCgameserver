advancement revoke @s only swon:player/consumed_item
execute unless score #state swon_state matches 1..4 run return 0
execute unless entity @s[tag=swon_alive] run return 0
execute unless data storage swon:runtime active[{id:"clause/extinction"}] run return 0
execute at @s unless dimension swon:arena run return 0
data modify storage swon:runtime used_item set value {}
execute store result storage swon:runtime used_item.id int 1 run scoreboard players get @s swon_id
function swon:disaster/item_used/clear_consumed with storage swon:runtime used_item
scoreboard players set @s swon_ext_use 0
