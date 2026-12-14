# 单个模块的地基：从 65 填到「底面-1」，顶部 4 层换泥土
# $(x) $(z) = 模块原点，$(base) = 模块底面 y，$(h) = base-66（从 65 到 base-1 的相对高度）
$execute in pubb:arena run execute positioned $(x) 65 $(z) run fill ~ ~ ~ ~47 ~$(h) ~47 minecraft:deepslate replace minecraft:air
$execute in pubb:arena run execute positioned $(x) $(base) $(z) run fill ~ ~-4 ~ ~47 ~-1 ~47 minecraft:dirt replace minecraft:deepslate
