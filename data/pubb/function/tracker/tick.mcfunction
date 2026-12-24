# 1) 延迟一拍原地补回指针并写入指向（满背包不掉落、不跳格、创造不刷物品、多玩家不串位）
execute as @a[scores={tracker_state=1..2}] at @s run function pubb:tracker/finish_use
# 2) 兜底：任意玩家持有残留 pending 占位指针（如从箱子/尸箱/地面取出）时立即还原为完整指针
execute as @a if items entity @s container.* minecraft:recovery_compass[minecraft:custom_data~{rims_tracker_pending:true}] run function pubb:tracker/restore_pending
execute as @a if items entity @s weapon.offhand minecraft:recovery_compass[minecraft:custom_data~{rims_tracker_pending:true}] run function pubb:tracker/restore_pending
execute as @a if items entity @s armor.* minecraft:recovery_compass[minecraft:custom_data~{rims_tracker_pending:true}] run function pubb:tracker/restore_pending
execute as @a if items entity @s player.cursor minecraft:recovery_compass[minecraft:custom_data~{rims_tracker_pending:true}] run function pubb:tracker/restore_pending
execute as @a if items entity @s player.crafting.* minecraft:recovery_compass[minecraft:custom_data~{rims_tracker_pending:true}] run function pubb:tracker/restore_pending
# 3) 掉在地上的指针恢复随机旋转（若含 pending 占位体则顺手还原为完整指针）
execute in pubb:arena as @e[type=minecraft:item] at @s run function pubb:tracker/dropped
