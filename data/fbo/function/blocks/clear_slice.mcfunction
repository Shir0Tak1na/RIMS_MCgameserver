# （macro）仅替换指定 Y 区间内的白色羊毛（每段最多 7 层，64×64×7=28,672 ≤ 32,768）。
$execute in fbo:arena run fill -32 $(y0) -32 31 $(y1) 31 minecraft:air replace minecraft:white_wool
