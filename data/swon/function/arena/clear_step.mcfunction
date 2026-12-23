# 分段清场：按 16×16×255 的区块柱扫，每 tick 只清一根（225 根 ≈ 11 秒）
scoreboard players operation mg_cx swon_map = mg_c swon_map
scoreboard players operation mg_cx swon_map %= #15 swon_map
scoreboard players operation mg_cx swon_map *= #16 swon_map
scoreboard players operation mg_cz swon_map = mg_c swon_map
scoreboard players operation mg_cz swon_map /= #15 swon_map
scoreboard players operation mg_cz swon_map *= #16 swon_map
scoreboard players operation mg_ex swon_map = mg_cx swon_map
scoreboard players add mg_ex swon_map 15
scoreboard players operation mg_ez swon_map = mg_cz swon_map
scoreboard players add mg_ez swon_map 15
execute store result storage swon:arena c.x1 int 1 run scoreboard players get mg_cx swon_map
execute store result storage swon:arena c.z1 int 1 run scoreboard players get mg_cz swon_map
execute store result storage swon:arena c.x2 int 1 run scoreboard players get mg_ex swon_map
execute store result storage swon:arena c.z2 int 1 run scoreboard players get mg_ez swon_map
function swon:arena/clear with storage swon:arena c
scoreboard players add mg_c swon_map 1
execute if score mg_c swon_map matches ..224 run schedule function swon:arena/clear_step 1t
execute if score mg_c swon_map matches 225.. run function swon:arena/step
