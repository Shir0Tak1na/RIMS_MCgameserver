# 1) 把 use_remainder 留下的 pending 占位指针原地替换回完整追踪指针
function pubb:tracker/restore_pending
# 2) 旧指针（无 use_remainder）兜底：仅当原触发槽位恰好为空时原地补回
execute if score @s tracker_slot matches 0 unless items entity @s hotbar.0 * run loot replace entity @s hotbar.0 loot pubb:item/tracking_pointer
execute if score @s tracker_slot matches 1 unless items entity @s hotbar.1 * run loot replace entity @s hotbar.1 loot pubb:item/tracking_pointer
execute if score @s tracker_slot matches 2 unless items entity @s hotbar.2 * run loot replace entity @s hotbar.2 loot pubb:item/tracking_pointer
execute if score @s tracker_slot matches 3 unless items entity @s hotbar.3 * run loot replace entity @s hotbar.3 loot pubb:item/tracking_pointer
execute if score @s tracker_slot matches 4 unless items entity @s hotbar.4 * run loot replace entity @s hotbar.4 loot pubb:item/tracking_pointer
execute if score @s tracker_slot matches 5 unless items entity @s hotbar.5 * run loot replace entity @s hotbar.5 loot pubb:item/tracking_pointer
execute if score @s tracker_slot matches 6 unless items entity @s hotbar.6 * run loot replace entity @s hotbar.6 loot pubb:item/tracking_pointer
execute if score @s tracker_slot matches 7 unless items entity @s hotbar.7 * run loot replace entity @s hotbar.7 loot pubb:item/tracking_pointer
execute if score @s tracker_slot matches 8 unless items entity @s hotbar.8 * run loot replace entity @s hotbar.8 loot pubb:item/tracking_pointer
execute if score @s tracker_slot matches 100 unless items entity @s weapon.offhand * run loot replace entity @s weapon.offhand loot pubb:item/tracking_pointer
# 3) 按结果写入指向或置为随机旋转
execute if score @s tracker_state matches 1 run function pubb:tracker/finish_aim
execute if score @s tracker_state matches 2 run function pubb:tracker/random
scoreboard players set @s tracker_state 0
scoreboard players set @s tracker_slot -1
