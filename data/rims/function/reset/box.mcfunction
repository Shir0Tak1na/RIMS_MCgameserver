# 先做一次全类型清理（保留地图装饰），下面具体类型是历史兜底
function rims:reset/entities
# 区域内的"残留实体"清理清单（想加/减类型直接改这里）
# 故意不含盔甲架/展示框/画，那些可能是地图装饰
# 区域：x -239..0 / z -239..0 / y -64..320
kill @e[x=-239,y=-64,z=-239,dx=240,dy=384,dz=240,type=minecraft:item]
kill @e[x=-239,y=-64,z=-239,dx=240,dy=384,dz=240,type=minecraft:experience_orb]
kill @e[x=-239,y=-64,z=-239,dx=240,dy=384,dz=240,type=minecraft:arrow]
kill @e[x=-239,y=-64,z=-239,dx=240,dy=384,dz=240,type=minecraft:spectral_arrow]
kill @e[x=-239,y=-64,z=-239,dx=240,dy=384,dz=240,type=minecraft:falling_block]
kill @e[x=-239,y=-64,z=-239,dx=240,dy=384,dz=240,type=minecraft:fireball]
kill @e[x=-239,y=-64,z=-239,dx=240,dy=384,dz=240,type=minecraft:small_fireball]
kill @e[x=-239,y=-64,z=-239,dx=240,dy=384,dz=240,type=minecraft:firework_rocket]
