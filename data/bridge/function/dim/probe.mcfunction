# 第一阶段测试入口：先把脚下区块强制加载（否则 fill 会报 That position is not loaded），
# 铺一小块落脚台，把执行者送进去，再撤掉 forceload
execute in bridge:arena run forceload add -1 -1 1 1
execute in bridge:arena run fill -3 65 -3 3 65 3 minecraft:smooth_stone
execute in bridge:arena run tp @s 0.5 66 0.5
execute in bridge:arena run forceload remove -1 -1 1 1
tellraw @s {"text":"[战桥] 已送入 bridge:arena：脚下是探针台，y=64 那一层应当是水","color":"green"}
