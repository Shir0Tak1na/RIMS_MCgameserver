# 第一阶段测试入口：在 y200 放一小块落脚台，把执行者送进 colorparty:arena
execute in colorparty:arena run fill -3 199 -3 3 199 3 minecraft:smooth_quartz
execute in colorparty:arena run tp @s 0.5 200 0.5
tellraw @s {"text":"[色盲派对] 已送入 colorparty:arena：脚下是探针台，周围应当是纯虚空","color":"green"}
