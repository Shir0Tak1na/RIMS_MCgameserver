# 对目标使用膨大菇（本函数以攻击者为执行者）
execute in pubb:arena run execute as @a[tag=rims_mush_pending,limit=1,sort=nearest,distance=..6] run function pubb:mushroom/apply_grow
clear @s minecraft:brown_mushroom[minecraft:custom_data~{rims_mushroom:"grow"}] 1
tellraw @s {"text":"已对目标使用膨大菇","color":"#d8a35a"}
