# 释放 Duel 接管的全局 gamerule（幂等，按快照恢复服主/其它玩法的原值）。
data modify storage rims:gr req set value {rule:"keep_inventory",owner:"duel"}
function rims:gamerule/release with storage rims:gr req
data modify storage rims:gr req set value {rule:"immediate_respawn",owner:"duel"}
function rims:gamerule/release with storage rims:gr req
