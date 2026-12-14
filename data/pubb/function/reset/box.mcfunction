# 先做一次全类型清理（保留地图装饰），下面具体类型是历史兜底
function pubb:reset/entities
# 区域内的"残留实体"清理清单（想加/减类型直接改这里）
# 故意不含盔甲架/展示框/画，那些可能是地图装饰
# 区域：x -120..119 / z -120..119 / y -64..320
execute in pubb:arena run kill @e[x=-120,y=-64,z=-120,dx=240,dy=384,dz=240,type=minecraft:item]
execute in pubb:arena run kill @e[x=-120,y=-64,z=-120,dx=240,dy=384,dz=240,type=minecraft:experience_orb]
execute in pubb:arena run kill @e[x=-120,y=-64,z=-120,dx=240,dy=384,dz=240,type=minecraft:arrow]
execute in pubb:arena run kill @e[x=-120,y=-64,z=-120,dx=240,dy=384,dz=240,type=minecraft:spectral_arrow]
execute in pubb:arena run kill @e[x=-120,y=-64,z=-120,dx=240,dy=384,dz=240,type=minecraft:falling_block]
execute in pubb:arena run kill @e[x=-120,y=-64,z=-120,dx=240,dy=384,dz=240,type=minecraft:fireball]
execute in pubb:arena run kill @e[x=-120,y=-64,z=-120,dx=240,dy=384,dz=240,type=minecraft:small_fireball]
execute in pubb:arena run kill @e[x=-120,y=-64,z=-120,dx=240,dy=384,dz=240,type=minecraft:firework_rocket]
