# PUBB 扩展实体每 tick 心跳（由 pubb:tick 调用，执行来源在 pubb:arena）。
# 注意：这里的 @e 故意不带 distance / 坐标参数。本版本的无位置选择器会扫描所有已加载维度，
# 配合 at @s 后每个实体仍在自己的维度执行——四类实体各处理一次，且不会漏掉被带出场地的扩展实体。
# 不要再按维度复制分支：那会让同一实体每 tick 被驱动四次（弹道 4 倍速、20t 布防变 5t）。
execute in pubb:arena as @e[type=minecraft:item_display,tag=rims_proj_flying] at @s run function pubb:projectile/tick/fly
execute in pubb:arena as @e[type=marker,tag=rims_trap_unarmed] at @s run function pubb:trap/tick/unarmed
execute in pubb:arena as @e[type=marker,tag=rims_trap_armed] at @s run function pubb:trap/tick/armed
execute in pubb:arena as @e[type=item,tag=!rims_ext_observed] at @s run function pubb:trap/tick/scan_item

execute as @a run tag @s remove rims_invisible
execute as @a if data entity @s {active_effects:[{id:"minecraft:invisibility"}]} run tag @s add rims_invisible
execute as @a[tag=rims_knock_active] at @s run function pubb:projectile/player_knock_tick
