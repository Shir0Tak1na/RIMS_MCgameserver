# 地下填充（4/4）：泥土 97..100；全部基层完成后才允许 done 标记地图就绪
execute in swon:arena run fill 0 97 0 239 100 239 minecraft:dirt replace minecraft:air
schedule function swon:arena/done 1t
