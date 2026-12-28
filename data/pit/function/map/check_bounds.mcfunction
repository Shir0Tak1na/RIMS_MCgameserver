# 宏：只允许取本维度内的存活参赛者，并按活动地图允许的 y 范围（#min_y..#max_y，跨度 #dy）判定。
# 由 session/tick 每 10 tick 以 with storage pit:map active 调用；x/z 固定 -56..56。
$execute as @a[tag=pit_player,tag=!pit_dead] at @s unless entity @s[x=-56,y=$(min_y),z=-56,dx=112,dy=$(dy),dz=112] run function pit:player/return
