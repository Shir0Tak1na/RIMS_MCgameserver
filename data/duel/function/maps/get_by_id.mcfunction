# (macro) 从当前 Kit 地图池按地图编号读回名称。
$data modify storage duel:maps picked set from storage duel:maps active_pool[{id:$(id)}]
