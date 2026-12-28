# （macro）清场单段切片：y0..y1（最多 7 层，64×64×7=28,672 ≤ 32,768）。
$execute in fbo:arena run fill -32 $(y0) -32 31 $(y1) 31 minecraft:air
