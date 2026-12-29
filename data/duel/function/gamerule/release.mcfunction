# 释放 Duel 单挑接管的全部全局 gamerule（含 BuildUHC 的 natural_health_regeneration；幂等并按快照恢复服主原值）。
data modify storage rims:gr req set value {rule:"natural_health_regeneration",owner:"duel"}
function rims:gamerule/release with storage rims:gr req
data modify storage rims:gr req set value {rule:"immediate_respawn",owner:"duel"}
function rims:gamerule/release with storage rims:gr req
data modify storage rims:gr req set value {rule:"keep_inventory",owner:"duel"}
function rims:gamerule/release with storage rims:gr req
