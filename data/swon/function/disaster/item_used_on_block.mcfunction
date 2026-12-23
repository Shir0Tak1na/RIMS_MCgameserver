advancement revoke @s only swon:player/used_on_block
execute unless score #state swon_state matches 1..4 run return 0
execute unless entity @s[tag=swon_alive] run return 0
execute unless data storage swon:runtime active[{id:"clause/extinction"}] run return 0
execute at @s unless dimension swon:arena run return 0
# 方块 / 桶 / 骨粉 / 打火石这类「对着方块用」：用完立刻清同名物品
data modify storage swon:runtime used_item set value {}
data modify storage swon:runtime used_item.item set from entity @s SelectedItem.id
execute unless data storage swon:runtime used_item.item run data modify storage swon:runtime used_item.item set from entity @s Inventory[{Slot:-106b}].id
execute unless data storage swon:runtime used_item.item run return 0
function swon:disaster/item_used/clear with storage swon:runtime used_item
scoreboard players set @s swon_ext_use 0
