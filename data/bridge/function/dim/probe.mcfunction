# 第一阶段测试入口：在水面上放一小块落脚台，把执行者送进 bridge:arena
execute in bridge:arena run fill -3 65 -3 3 65 3 minecraft:smooth_stone
execute in bridge:arena run tp @s 0.5 66 0.5
tellraw @s {"text":"[战桥] 已送入 bridge:arena：脚下是探针台，y=64 那一层应当是水","color":"green"}
