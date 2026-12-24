# 调用前 rng.n 已由 pick 写入总权重（int）。random value 的边界用宏展开。
$execute store result score #mg_r fbo_mapgen run random value 1..$(n)
