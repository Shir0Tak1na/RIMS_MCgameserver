# 申请接管战桥所需的全局 gamerule（keep_inventory / pvp / immediate_respawn）。
data modify storage rims:gr req set value {rule:"keep_inventory",owner:"bridge",val:"true"}
function rims:gamerule/acquire with storage rims:gr req
data modify storage rims:gr req set value {rule:"pvp",owner:"bridge",val:"true"}
function rims:gamerule/acquire with storage rims:gr req
data modify storage rims:gr req set value {rule:"immediate_respawn",owner:"bridge",val:"true"}
function rims:gamerule/acquire with storage rims:gr req
