# 第一阶段测试入口：先把脚下区块强制加载（否则 fill 会报 That position is not loaded），
# 铺一小块落脚台，把执行者送进去，再撤掉 forceload
execute in pubb:arena run forceload add -1 -1 1 1
execute in pubb:arena run fill -3 99 -3 3 99 3 minecraft:stone
execute in pubb:arena run tp @s 0.5 100 0.5
execute in pubb:arena run forceload remove -1 -1 1 1
tellraw @s {"text":"[PUBB] 已送入 pubb:arena：脚下是探针石台，周围应当是纯虚空","color":"green"}
