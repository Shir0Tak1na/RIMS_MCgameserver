# 地下填充（1/4）：深板岩 65..78
forceload add -239 -239 0 0
fill -239 65 -239 0 78 0 minecraft:deepslate replace minecraft:air
schedule function rims:mapgen/fill_under2 40t
