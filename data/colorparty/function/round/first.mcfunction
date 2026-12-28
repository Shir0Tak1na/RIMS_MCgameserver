scoreboard players set round cp_round 1
# 正式入场前：若被征召的报名者还在天坑对局，先按正常离场退出天坑并回主世界，再随机传送进色盲派对
# 直接开启（mode2）与报名到点（mode1）都只在首次 round/first 经过这里
execute as @a[tag=cp_joined,tag=pit_player] run function rims:transfer/leave_pit
execute as @a[tag=cp_joined] run tag @s add cp_alive
execute as @a[tag=cp_alive] run function colorparty:player/tp_random
function colorparty:round/start
