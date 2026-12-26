# （macro）申请修改并接管一项布尔型全局 gamerule：req = {rule:"<id>", owner:"<id>", val:"true"|"false"}
# 仅在当前没有任何 owner 持有该规则时才快照服主原值；重复 acquire 幂等且不覆盖快照。
scoreboard objectives add rims_gr dummy
execute unless data storage rims:gr owners run data modify storage rims:gr owners set value {}
$execute unless data storage rims:gr owners.$(rule)[0] store result score #old_$(rule) rims_gr run gamerule $(rule)
$execute unless data storage rims:gr owners.$(rule)[0] run scoreboard players set #saved_$(rule) rims_gr 1
$execute unless data storage rims:gr owners.$(rule) run data modify storage rims:gr owners.$(rule) set value []
$data remove storage rims:gr owners.$(rule)[{owner:"$(owner)"}]
$data modify storage rims:gr owners.$(rule) append value {owner:"$(owner)"}
$gamerule $(rule) $(val)
