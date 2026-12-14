# 一次建场：清空整列 → 备份壳 → 交给 regen 算色块并铺第一张棋盘
scoreboard players set #ready cp_tmp 0
execute in colorparty:arena run fill -32 198 -32 31 301 31 minecraft:air

execute in colorparty:arena run fill -32 299 -32 31 299 31 minecraft:barrier
execute in colorparty:arena run fill -32 301 -32 31 301 31 minecraft:barrier
execute in colorparty:arena run fill -32 300 -32 -32 300 31 minecraft:barrier
execute in colorparty:arena run fill 31 300 -32 31 300 31 minecraft:barrier
execute in colorparty:arena run fill -32 300 -32 31 300 -32 minecraft:barrier
execute in colorparty:arena run fill -32 300 31 31 300 31 minecraft:barrier

scoreboard players set #gen_mode cp_tmp 1
function colorparty:arena/regen
function colorparty:ui/setup
