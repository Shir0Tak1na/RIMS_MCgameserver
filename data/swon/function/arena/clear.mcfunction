# 宏：清掉一根 16×16 区块柱的 65..319（基岩/虚空层不碰）
# 拆成 4 段：16×64×16 = 16384 格/条，避免单条 fill 太大被 max_block_modifications 限制时整条静默失败
# （洪水/岩浆可以涨到 215 以上，这里必须一路清到世界顶 319）
$execute in swon:arena run fill $(x1) 65 $(z1) $(x2) 128 $(z2) air
$execute in swon:arena run fill $(x1) 129 $(z1) $(x2) 192 $(z2) air
$execute in swon:arena run fill $(x1) 193 $(z1) $(x2) 256 $(z2) air
$execute in swon:arena run fill $(x1) 257 $(z1) $(x2) 319 $(z2) air
