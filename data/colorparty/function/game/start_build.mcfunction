# 区块加载完成后的真正建场；建完把玩家放到等待平台
scoreboard players set #build_wait cp_tmp -1
execute if score regen_floor cp_cfg matches 1 run function colorparty:arena/build
execute if score regen_floor cp_cfg matches 0 unless score #ready cp_tmp matches 1 run function colorparty:arena/build
execute in colorparty:arena run execute as @a[tag=cp_joined] run tp @s 0.5 217 0.5 180 0
execute if score regen_floor cp_cfg matches 0 if score #ready cp_tmp matches 1 run function colorparty:game/to_countdown
