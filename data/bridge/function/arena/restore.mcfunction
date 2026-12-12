execute unless score #ready br_tmp matches 1 run return 0
# 缓冲区：战场顶面 98 与备份底面 100 之间只留 y=99，清掉箭/雪球/下落方块
fill -870 99 -311 -834 99 -199 minecraft:air
clone -870 100 -311 -834 134 -199 -870 64 -311 replace
kill @e[type=!player,x=-871,y=63,z=-313,dx=39,dy=38,dz=117]
