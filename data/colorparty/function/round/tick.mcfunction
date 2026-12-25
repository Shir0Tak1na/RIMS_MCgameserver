scoreboard players remove timer cp_time 1
execute if score timer cp_time matches ..0 run function colorparty:round/collapse

scoreboard players operation #sec cp_time = timer cp_time
scoreboard players operation #sec cp_time /= #20 cp_tmp
execute if score state cp_state matches 3 run title @a actionbar {"text":"剩余 ","color":"yellow","extra":[{"score":{"name":"#sec","objective":"cp_time"}},{"text":" 秒","color":"yellow"}]}
execute in colorparty:arena run execute if score state cp_state matches 3 if score #sec cp_time matches 3 run playsound minecraft:block.note_block.hat master @a[distance=0..] 0 201 0 1 1
execute in colorparty:arena run execute if score state cp_state matches 3 if score #sec cp_time matches 2 run playsound minecraft:block.note_block.hat master @a[distance=0..] 0 201 0 1 1.2
execute in colorparty:arena run execute if score state cp_state matches 3 if score #sec cp_time matches 1 run playsound minecraft:block.note_block.hat master @a[distance=0..] 0 201 0 1 1.4

execute if score state cp_state matches 3 as @a[tag=cp_alive] store result score @s cp_y run data get entity @s Pos[1]
execute if score state cp_state matches 3 as @a[tag=cp_alive] run execute if score @s cp_y <= #fall_min cp_tmp run function colorparty:player/eliminate
execute if score state cp_state matches 3 run function colorparty:round/count_alive
