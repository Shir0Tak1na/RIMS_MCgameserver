# 在 duel:arena 清空标准竞技场区域（x/z=-24..24，y=54..96，每段 49×49×11=26411 ≤ 32768）并清实体
fill -24 54 -24 24 64 24 minecraft:air
fill -24 65 -24 24 75 24 minecraft:air
fill -24 76 -24 24 86 24 minecraft:air
fill -24 87 -24 24 96 24 minecraft:air
kill @e[type=!minecraft:player,distance=0..]
