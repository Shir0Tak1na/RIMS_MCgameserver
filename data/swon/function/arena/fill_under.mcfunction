# 地下填充（1/4）：深板岩 65..78，只填空气，保留模块已有的非空气方块
execute in swon:arena run forceload add 0 0 239 239
execute in swon:arena run fill 0 65 0 239 78 239 minecraft:deepslate replace minecraft:air
schedule function swon:arena/fill_under2 40t
