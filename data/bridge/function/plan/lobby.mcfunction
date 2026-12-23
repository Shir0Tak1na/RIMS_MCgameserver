# 大厅等待（对齐 PUBB 原本的开局）：参赛者回等待区、清包 / 效果 / 末影箱、切冒险
# 只处理 split 后带 br_red / br_blue 队标的参赛者；创造 / 旁观是观众，不动
execute in minecraft:overworld run tp @a[tag=br_red] -361 92 -307
execute in minecraft:overworld run tp @a[tag=br_blue] -361 92 -307
execute as @a[tag=br_red] run function bridge:plan/lobby_clear
execute as @a[tag=br_blue] run function bridge:plan/lobby_clear
gamemode adventure @a[tag=br_red]
gamemode adventure @a[tag=br_blue]
setworldspawn -361 92 -307
