# 释放色盲派对接管的 pvp gamerule（幂等，按快照恢复服主原值）。
data modify storage rims:gr req set value {rule:"pvp",owner:"colorparty"}
function rims:gamerule/release with storage rims:gr req
