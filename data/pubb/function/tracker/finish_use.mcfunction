# 1) 把 use_remainder 留下的 pending 占位指针原地替换回完整追踪指针
scoreboard players set #tracker_restored rims_game 0
execute if items entity @s container.* minecraft:recovery_compass[minecraft:custom_data~{rims_tracker_pending:true}] run scoreboard players set #tracker_restored rims_game 1
execute if items entity @s weapon.offhand minecraft:recovery_compass[minecraft:custom_data~{rims_tracker_pending:true}] run scoreboard players set #tracker_restored rims_game 1
execute if items entity @s armor.* minecraft:recovery_compass[minecraft:custom_data~{rims_tracker_pending:true}] run scoreboard players set #tracker_restored rims_game 1
execute if items entity @s player.cursor minecraft:recovery_compass[minecraft:custom_data~{rims_tracker_pending:true}] run scoreboard players set #tracker_restored rims_game 1
execute if items entity @s player.crafting.* minecraft:recovery_compass[minecraft:custom_data~{rims_tracker_pending:true}] run scoreboard players set #tracker_restored rims_game 1
execute if score #tracker_restored rims_game matches 1 run function pubb:tracker/restore_pending
# 2) 旧指针（无 use_remainder）兜底：仅当未还原任何 pending 且记录了旧槽位时才检查原槽位
execute if score #tracker_restored rims_game matches 0 if score @s tracker_slot matches 0.. run function pubb:tracker/restore_legacy_slot
# 3) 按结果写入指向或置为随机旋转
execute if score @s tracker_state matches 1 run function pubb:tracker/finish_aim
execute if score @s tracker_state matches 2 run function pubb:tracker/random
scoreboard players set @s tracker_state 0
scoreboard players set @s tracker_slot -1
