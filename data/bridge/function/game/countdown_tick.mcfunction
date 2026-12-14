gamerule keep_inventory true
scoreboard players remove #countdown br_tmp 1
execute if score #countdown br_tmp matches 40 run title @a actionbar {"text":"2","color":"gold","bold":true}
execute if score #countdown br_tmp matches 20 run title @a actionbar {"text":"1","color":"gold","bold":true}
execute if score #countdown br_tmp matches 0 run function bridge:game/go
