# 第一阶段测试入口：在 0,0 放一小块落脚台，把执行者送进 pubb:arena
# 只是探针，第二阶段会被真正的开局流程取代
execute in pubb:arena run fill -3 99 -3 3 99 3 minecraft:stone
execute in pubb:arena run tp @s 0.5 100 0.5
tellraw @s {"text":"[PUBB] 已送入 pubb:arena：脚下是探针石台，周围应当是纯虚空","color":"green"}
