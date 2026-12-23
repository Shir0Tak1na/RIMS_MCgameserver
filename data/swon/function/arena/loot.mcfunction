# 地面物资：在场地里随机撒 20 个木桶，用 PUBB 的战利品表装填（poor / medium / rich）
# 每次建完场（arena/done）自动撒一次，位置取该列最上层可站立方块的正上方
scoreboard players set #loot_i swon_map 0
scoreboard players set #loot_n swon_map 20
function swon:arena/loot_loop
