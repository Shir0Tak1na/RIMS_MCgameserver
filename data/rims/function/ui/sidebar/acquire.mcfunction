# （macro）申请侧栏所有权：req = {owner:"<id>", obj:"<objective>"}
# 幂等：先移除同 owner 旧项，再追加到栈顶并 sync。
execute unless data storage rims:ui stack run data modify storage rims:ui stack set value []
$data remove storage rims:ui stack[{owner:"$(owner)"}]
$data modify storage rims:ui stack append value {owner:"$(owner)",obj:"$(obj)"}
function rims:ui/sidebar/sync
