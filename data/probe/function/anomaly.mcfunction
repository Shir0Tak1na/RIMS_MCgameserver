# 异常探针：只报不符合预期的情况
scoreboard objectives add probe dummy
scoreboard players set #an probe 0
tellraw @s [{"text":"── 异常自检 ──","color":"dark_red"}]
# 1 PUBB 对局中但圈心缺失
execute if score state rims_game matches 4..7 unless entity @e[type=armor_stand,tag=zonez_centre,limit=1] run tellraw @s [{"text":"[PUBB] 对局进行中却没有圈心标记：进度条不走、缩圈中心不对","color":"red"}]
execute if score state rims_game matches 4..7 unless entity @e[type=armor_stand,tag=zonez_centre,limit=1] run scoreboard players add #an probe 1
# 2 PUBB 对局中但物资点数为 0
execute if score state rims_game matches 4..7 if score #loot_pts rims_game matches 0 run tellraw @s [{"text":"[PUBB] 对局进行中但地面物资点为 0：撒点链路可能断了","color":"red"}]
execute if score state rims_game matches 4..7 if score #loot_pts rims_game matches 0 run scoreboard players add #an probe 1
# 3 战桥运行中但就绪标记为 0
execute if score state br_state matches 1..5 unless score #ready br_tmp matches 1 run tellraw @s [{"text":"[战桥] 运行中但 #ready 不是 1：场地可能没建，restore 会被跳过","color":"red"}]
execute if score state br_state matches 1..5 unless score #ready br_tmp matches 1 run scoreboard players add #an probe 1
# 4 派对运行中但棋盘不在
execute in colorparty:arena if score state cp_state matches 1..5 if block 0 200 0 minecraft:air run tellraw @s [{"text":"[派对] 运行中但棋盘缺失（y200 中心是空气）","color":"red"}]
execute in colorparty:arena if score state cp_state matches 1..5 if block 0 200 0 minecraft:air run scoreboard players add #an probe 1
# 5 三个玩法同时运行（互斥被破坏）
execute if score state rims_game matches 1..7 if score state br_state matches 1..5 run tellraw @s [{"text":"[互斥] PUBB 与战桥同时在运行","color":"red"}]
execute if score state rims_game matches 1..7 if score state br_state matches 1..5 run scoreboard players add #an probe 1
execute if score state rims_game matches 1..7 if score state cp_state matches 1..5 run tellraw @s [{"text":"[互斥] PUBB 与色盲派对同时在运行","color":"red"}]
execute if score state rims_game matches 1..7 if score state cp_state matches 1..5 run scoreboard players add #an probe 1
execute if score state br_state matches 1..5 if score state cp_state matches 1..5 run tellraw @s [{"text":"[互斥] 战桥与色盲派对同时在运行","color":"red"}]
execute if score state br_state matches 1..5 if score state cp_state matches 1..5 run scoreboard players add #an probe 1
tellraw @s [{"text":"异常项合计 ","color":"gray"},{"score":{"name":"#an","objective":"probe"}}]
execute if score #an probe matches 0 run tellraw @s [{"text":"未发现已知异常。","color":"green"}]
