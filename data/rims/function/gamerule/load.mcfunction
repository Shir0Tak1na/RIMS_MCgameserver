# RIMS 全局 gamerule 原值快照与所有权服务初始化（保留已有 owners 与 #old_* 快照）
scoreboard objectives add rims_gr dummy
execute unless data storage rims:gr owners run data modify storage rims:gr owners set value {}
