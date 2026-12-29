# (macro) 根据 uid / kit / key / def 解析目标槽位写入 work.slot
$data modify storage rims:layout work.slot set value "$(def)"
$execute if data storage rims:layout players.p$(uid).$(kit).$(key) run data modify storage rims:layout work.slot set from storage rims:layout players.p$(uid).$(kit).$(key)
