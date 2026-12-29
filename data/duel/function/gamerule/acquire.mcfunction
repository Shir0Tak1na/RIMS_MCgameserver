# 申请接管 Duel 单挑所需的全局 gamerule（keep_inventory / immediate_respawn）。
data modify storage rims:gr req set value {rule:"keep_inventory",owner:"duel",val:"true"}
function rims:gamerule/acquire with storage rims:gr req
data modify storage rims:gr req set value {rule:"immediate_respawn",owner:"duel",val:"true"}
function rims:gamerule/acquire with storage rims:gr req
