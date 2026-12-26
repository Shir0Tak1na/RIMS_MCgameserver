# （macro）在 [0, max_idx] 范围内随机抽取索引写入 #pick_idx duel_tmp
$execute store result score #pick_idx duel_tmp run random value 0..$(max_idx)
