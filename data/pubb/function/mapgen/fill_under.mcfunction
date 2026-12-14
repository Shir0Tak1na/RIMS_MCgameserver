# 地下填充（1/4）：深板岩 65..78
execute in pubb:arena run forceload add -120 -120 119 119
execute in pubb:arena run fill -120 65 -120 119 78 119 minecraft:deepslate replace minecraft:air
schedule function pubb:mapgen/fill_under2 40t
