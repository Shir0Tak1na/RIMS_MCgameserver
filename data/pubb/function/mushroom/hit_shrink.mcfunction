# 对目标使用缩小菇（本函数以攻击者为执行者）
execute in pubb:arena run execute as @a[tag=rims_mush_pending,limit=1,sort=nearest,distance=..6] run function pubb:mushroom/apply_shrink
clear @s minecraft:red_mushroom[minecraft:custom_data~{rims_mushroom:"shrink"}] 1
tellraw @s {"text":"已对目标使用缩小菇","color":"#ff6b6b"}
