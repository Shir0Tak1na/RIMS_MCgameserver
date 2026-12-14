# 准备区：开局前等待、结算后归位都在这里（PUBB 场地已搬到独立维度 pubb:arena）
# 只把参赛者（生存/冒险）送进去；创造/旁观是观众，留在原地，不强制拉人
execute in pubb:arena run forceload add -1 -1 1 1
execute in pubb:arena run fill -4 119 -4 4 119 4 minecraft:smooth_stone
execute in pubb:arena run tp @a[gamemode=!creative,gamemode=!spectator] -0.5 120 -0.5
execute in pubb:arena run forceload remove -1 -1 1 1
