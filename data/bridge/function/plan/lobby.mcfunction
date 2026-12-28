# 大厅等待（对齐 PUBB 原本的开局）：参赛者回等待区、清包 / 效果 / 末影箱、切冒险
# 只处理 split 后带 br_red / br_blue 队标的参赛者；创造 / 旁观是观众，不动
# 其中若有人正在天坑对局：先按正常离场退出天坑（清会话状态/背包并回主世界），再由战桥统一送进等待区
execute as @a[tag=br_red,tag=pit_player] run function rims:transfer/leave_pit
execute as @a[tag=br_blue,tag=pit_player] run function rims:transfer/leave_pit
execute in minecraft:overworld run tp @a[tag=br_red] -361 92 -307
execute in minecraft:overworld run tp @a[tag=br_blue] -361 92 -307
execute as @a[tag=br_red] run function bridge:plan/lobby_clear
execute as @a[tag=br_blue] run function bridge:plan/lobby_clear
gamemode adventure @a[tag=br_red]
gamemode adventure @a[tag=br_blue]
setworldspawn -361 92 -307
