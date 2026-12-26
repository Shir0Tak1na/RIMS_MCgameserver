# 按 cp_cfg 申请接管色盲派对的 pvp gamerule。
data remove storage rims:gr req
execute if score pvp cp_cfg matches 1 run data modify storage rims:gr req set value {rule:"pvp",owner:"colorparty",val:"true"}
execute if score pvp cp_cfg matches 0 run data modify storage rims:gr req set value {rule:"pvp",owner:"colorparty",val:"false"}
execute if score pvp cp_cfg matches 0..1 run function rims:gamerule/acquire with storage rims:gr req
