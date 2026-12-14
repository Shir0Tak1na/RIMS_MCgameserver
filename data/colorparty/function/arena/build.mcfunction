# 一次建场：清空整列 → 等待平台/观战平台 → 备份壳 → 清空地板 → 重置生成计数
scoreboard players set #ready cp_tmp 0
execute in colorparty:arena run fill -32 198 -32 31 301 31 minecraft:air

execute in colorparty:arena run fill -20 216 -8 19 216 7 minecraft:smooth_quartz
execute in colorparty:arena run fill -20 217 -8 19 218 -8 minecraft:barrier
execute in colorparty:arena run fill -20 217 7 19 218 7 minecraft:barrier
execute in colorparty:arena run fill -20 217 -8 -20 218 7 minecraft:barrier
execute in colorparty:arena run fill 19 217 -8 19 218 7 minecraft:barrier

execute in colorparty:arena run fill -20 220 12 19 220 21 minecraft:smooth_quartz

execute in colorparty:arena run fill -32 299 -32 31 299 31 minecraft:barrier
execute in colorparty:arena run fill -32 301 -32 31 301 31 minecraft:barrier
execute in colorparty:arena run fill -32 300 -32 -32 300 31 minecraft:barrier
execute in colorparty:arena run fill 31 300 -32 31 300 31 minecraft:barrier
execute in colorparty:arena run fill -32 300 -32 31 300 -32 minecraft:barrier
execute in colorparty:arena run fill -32 300 31 31 300 31 minecraft:barrier

execute in colorparty:arena run fill -30 200 -30 29 200 29 minecraft:air
scoreboard players set #ti cp_tmp 0
scoreboard players set #best cp_tmp 1
scoreboard players set #max cp_tmp 0
scoreboard players set #20 cp_tmp 20
scoreboard players set #3 cp_tmp 3
scoreboard players set #base_x cp_tmp -30
scoreboard players set #base_z cp_tmp -30
scoreboard players set #floor_y cp_tmp 200
scoreboard players set #c1 cp_count 0
scoreboard players set #c2 cp_count 0
scoreboard players set #c3 cp_count 0
scoreboard players set #c4 cp_count 0
scoreboard players set #c5 cp_count 0
scoreboard players set #c6 cp_count 0
scoreboard players set #c7 cp_count 0
scoreboard players set #c8 cp_count 0
scoreboard players set #c9 cp_count 0
scoreboard players set #c10 cp_count 0
scoreboard players set #c11 cp_count 0
scoreboard players set #c12 cp_count 0
scoreboard players set #c13 cp_count 0
scoreboard players set #c14 cp_count 0
scoreboard players set #c15 cp_count 0
scoreboard players set #c16 cp_count 0
function colorparty:ui/setup
