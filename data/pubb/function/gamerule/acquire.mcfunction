# 申请接管 PUBB 所需的全局 gamerule（keep_inventory / immediate_respawn）。
data modify storage rims:gr req set value {rule:"keep_inventory",owner:"pubb",val:"true"}
function rims:gamerule/acquire with storage rims:gr req
data modify storage rims:gr req set value {rule:"immediate_respawn",owner:"pubb",val:"true"}
function rims:gamerule/acquire with storage rims:gr req
data modify storage rims:gr req set value {rule:"locator_bar",owner:"pubb",val:"false"}
function rims:gamerule/acquire with storage rims:gr req
