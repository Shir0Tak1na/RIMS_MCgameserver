execute unless score #ready br_tmp matches 1 run return 0
fill 1960 213 -10 2040 292 10 minecraft:air
clone 1960 294 -10 2040 312 10 1960 194 -10 replace
kill @e[type=!player,x=1959,y=193,z=-11,dx=83,dy=100,dz=23]
