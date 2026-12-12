scoreboard players remove #countdown cp_tmp 1
execute if score #countdown cp_tmp matches 40 run title @a title {"text":"2","color":"aqua","bold":true}
execute if score #countdown cp_tmp matches 20 run title @a title {"text":"1","color":"aqua","bold":true}
execute if score #countdown cp_tmp matches 0 run function colorparty:round/first
