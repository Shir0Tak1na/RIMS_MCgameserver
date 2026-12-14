# 宏：清掉一根 16x16 区块柱的 65..319（x1/x2/z1/z2 由 clear_step 每 tick 写进 storage）
$execute in pubb:arena run fill $(x1) 65 $(z1) $(x2) 319 $(z2) air
