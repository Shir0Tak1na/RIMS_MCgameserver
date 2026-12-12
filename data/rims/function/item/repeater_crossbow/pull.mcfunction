# 宏函数：把快捷栏槽位 $(slot) 的物品读进 storage（必须包含 $(slot)，否则整包 reload 会中断）
$data modify storage rims:rep item set from entity @s Inventory[{Slot:$(slot)b}]
