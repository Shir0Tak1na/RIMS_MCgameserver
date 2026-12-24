# 延迟一拍原地补回指针并写入指向（满背包不掉落、不跳格、创造不刷物品、多玩家不串位）
execute as @a[scores={tracker_state=1..2}] at @s run function pubb:tracker/finish_use
# 掉在地上的指针恢复随机旋转（若含 pending 占位体则顺手还原为完整指针）
execute in pubb:arena as @e[type=minecraft:item] at @s run function pubb:tracker/dropped
