# （macro）从 active_pool[idx] 取出地图条目到 picked
$data modify storage duel:maps picked set from storage duel:maps active_pool[$(idx)]
