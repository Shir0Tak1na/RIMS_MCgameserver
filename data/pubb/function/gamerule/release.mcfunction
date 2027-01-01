# 释放 PUBB 接管的全局 gamerule（幂等，按快照恢复服主原值）。
data modify storage rims:gr req set value {rule:"keep_inventory",owner:"pubb"}
function rims:gamerule/release with storage rims:gr req
data modify storage rims:gr req set value {rule:"immediate_respawn",owner:"pubb"}
function rims:gamerule/release with storage rims:gr req
data modify storage rims:gr req set value {rule:"locator_bar",owner:"pubb"}
function rims:gamerule/release with storage rims:gr req
