# （macro）释放一项布尔型全局 gamerule 的所有权：req = {rule:"<id>", owner:"<id>"}
# 幂等且不越权：仅当 owner 确在列表内才移除；仅当最后一个 owner 退出时才按快照恢复服主原值。
scoreboard objectives add rims_gr dummy
execute unless data storage rims:gr owners run data modify storage rims:gr owners set value {}
$execute unless data storage rims:gr owners.$(rule)[{owner:"$(owner)"}] run return 0
$data remove storage rims:gr owners.$(rule)[{owner:"$(owner)"}]
$execute if data storage rims:gr owners.$(rule)[0] run return 0
$execute if score #saved_$(rule) rims_gr matches 1 if score #old_$(rule) rims_gr matches 1 run gamerule $(rule) true
$execute if score #saved_$(rule) rims_gr matches 1 if score #old_$(rule) rims_gr matches 0 run gamerule $(rule) false
$scoreboard players set #saved_$(rule) rims_gr 0
