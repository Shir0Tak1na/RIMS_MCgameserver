$data modify storage swon:runtime used_item.item set from storage swon:runtime extinction_items.$(id)
execute unless data storage swon:runtime used_item.item run return 0
function swon:disaster/item_used/clear with storage swon:runtime used_item
$data remove storage swon:runtime extinction_items.$(id)
