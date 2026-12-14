# 地下填充（4/4）：泥土 97..100，然后挖 endfield 地下
execute in pubb:arena run fill -120 97 -120 119 100 119 minecraft:dirt replace minecraft:air
schedule function pubb:mapgen/carve 40t
