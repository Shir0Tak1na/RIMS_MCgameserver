# 释放天弃之子接管的全局 gamerule（含可能残留的 necro_contract 锁；幂等并按快照恢复服主原值）。
data modify storage rims:gr req set value {rule:"immediate_respawn",owner:"swon_necro"}
function rims:gamerule/release with storage rims:gr req
data modify storage rims:gr req set value {rule:"immediate_respawn",owner:"swon"}
function rims:gamerule/release with storage rims:gr req
data modify storage rims:gr req set value {rule:"keep_inventory",owner:"swon"}
function rims:gamerule/release with storage rims:gr req
