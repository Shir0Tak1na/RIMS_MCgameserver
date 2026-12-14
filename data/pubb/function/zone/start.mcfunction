# 一条命令启动整套流程：初始化 + 自动进入第一阶段
# 在**主世界**里跑：这一步玩家还在主世界等待（真正入场发生在 drop/launch 或地面的撒点那一步），
# 场地里的方块命令各自带 execute in pubb:arena，不受本上下文影响。
execute in minecraft:overworld run function pubb:zone/start/begin
