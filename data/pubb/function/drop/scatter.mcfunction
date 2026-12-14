# 单人落点：场地 x/z 都是 -240..0，留 10 格边距就是 -230..-10
execute store result score #x rims_drop run random value -230..-10
execute store result score #z rims_drop run random value -230..-10
execute store result storage pubb:drop args.x int 1 run scoreboard players get #x rims_drop
execute store result storage pubb:drop args.z int 1 run scoreboard players get #z rims_drop
execute store result storage pubb:drop args.y int 1 run scoreboard players get drop_high rims_drop

# 调试：带 debug 标记的人能看到自己的目标落点

function pubb:drop/tp with storage pubb:drop args

# 兜底：传送后如果人不在场地范围内，直接扔到地图中心上空
# （防止宏参数异常时只抬了 Y、x/z 还留在原地的老问题）
execute in pubb:arena run execute as @s unless entity @s[x=-240,y=200,z=-240,dx=240,dy=200,dz=240] run tp @s -120 300 -120
