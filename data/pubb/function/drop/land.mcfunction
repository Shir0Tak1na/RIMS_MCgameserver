# 单人落地：收回鞘翅（任意格）、清缓降、摘标记
# 起飞后 2 秒内不判定，避免 tp 完那一 tick 的 OnGround 还是旧值
execute if score drop_grace rims_drop matches 1.. run return 0
tag @s remove skydiving
clear @s minecraft:elytra
execute at @s run kill @e[type=item,nbt={Item:{id:"minecraft:elytra",components:{"minecraft:custom_data":{pubb_drop_elytra:1b}}}},distance=..10]
effect clear @s minecraft:slow_falling
effect clear @s minecraft:saturation
clear @s minecraft:firework_rocket
