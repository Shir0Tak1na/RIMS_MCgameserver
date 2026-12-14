# 第一阶段测试入口：先把脚下区块强制加载（否则 fill 会报 That position is not loaded），
# 铺一小块落脚台，把执行者送进去，再撤掉 forceload
execute in colorparty:arena run forceload add -1 -1 1 1
execute in colorparty:arena run fill -3 199 -3 3 199 3 minecraft:smooth_quartz
execute in colorparty:arena run tp @s 0.5 200 0.5
execute in colorparty:arena run forceload remove -1 -1 1 1
tellraw @s {"text":"[色盲派对] 已送入 colorparty:arena：脚下是探针台，周围应当是纯虚空","color":"green"}
