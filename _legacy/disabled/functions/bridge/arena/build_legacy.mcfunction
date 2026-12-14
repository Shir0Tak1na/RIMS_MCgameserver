# 【归档】旧版战桥场地生成器（1959..2041 / y194..313 那套硬编码场地）
# 现役 arena/build 已改为「以当前手工地图为准，只拍快照」，本文件不再被任何函数调用。
# 何时用：想回到旧的红蓝混凝土场地时，把本文件复制回 data/bridge/function/arena/ 并手动启用。
# 首次建场：清空整列 → 建双方基地/独木桥/洞口 → 备份壳 → 快照
scoreboard players set #ready br_tmp 0
fill 1959 193 -11 2041 313 11 minecraft:air

fill 1962 200 -6 1979 200 6 minecraft:red_concrete
fill 2021 200 -6 2038 200 6 minecraft:blue_concrete
fill 1980 200 0 2020 200 0 minecraft:smooth_stone

fill 1962 201 -6 1962 204 6 minecraft:red_concrete
fill 2038 201 -6 2038 204 6 minecraft:blue_concrete
fill 1962 201 -6 1979 203 -6 minecraft:red_concrete
fill 1962 201 6 1979 203 6 minecraft:red_concrete
fill 2021 201 -6 2038 203 -6 minecraft:blue_concrete
fill 2021 201 6 2038 203 6 minecraft:blue_concrete

fill 1963 200 -1 1965 200 1 minecraft:air
fill 2035 200 -1 2037 200 1 minecraft:air

fill 1968 200 -1 1972 200 1 minecraft:smooth_quartz
fill 2028 200 -1 2032 200 1 minecraft:smooth_quartz

fill 1959 293 -11 2041 293 11 minecraft:barrier
fill 1959 313 -11 2041 313 11 minecraft:barrier
fill 1959 294 -11 1959 312 11 minecraft:barrier
fill 2041 294 -11 2041 312 11 minecraft:barrier
fill 1959 294 -11 2041 312 -11 minecraft:barrier
fill 1959 294 11 2041 312 11 minecraft:barrier

function bridge:arena/snapshot
scoreboard players set #ready br_tmp 1
