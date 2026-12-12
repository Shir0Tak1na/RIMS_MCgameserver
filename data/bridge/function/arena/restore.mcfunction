execute unless score #ready br_tmp matches 1 run return 0
# 备份在独立区域（-617 64 -262 ~ -581 98 -150），不再有上下叠放，无需缓冲层
clone -617 64 -262 -581 98 -150 -870 64 -311 replace
kill @e[type=!player,x=-871,y=63,z=-313,dx=39,dy=38,dz=117]
