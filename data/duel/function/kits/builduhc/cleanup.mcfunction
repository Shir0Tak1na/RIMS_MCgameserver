# Kit 3：BuildUHC 结束清理：经 rims:gamerule 释放 natural_health_regeneration 并按快照恢复服主原值
data modify storage rims:gr req set value {rule:"natural_health_regeneration",owner:"duel"}
function rims:gamerule/release with storage rims:gr req
