# 释放战桥接管的全局 gamerule（幂等，按快照恢复服主原值）。
data modify storage rims:gr req set value {rule:"keep_inventory",owner:"bridge"}
function rims:gamerule/release with storage rims:gr req
data modify storage rims:gr req set value {rule:"pvp",owner:"bridge"}
function rims:gamerule/release with storage rims:gr req
data modify storage rims:gr req set value {rule:"immediate_respawn",owner:"bridge"}
function rims:gamerule/release with storage rims:gr req
