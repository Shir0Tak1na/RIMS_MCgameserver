scoreboard players add #ui cp_tmp 1
execute if score #ui cp_tmp matches 10.. run function colorparty:ui/update
execute if score #ui cp_tmp matches 10.. run scoreboard players set #ui cp_tmp 0
