# （macro）释放侧栏所有权：req = {owner:"<id>"}
# 幂等且不越权：仅当 owner 确在栈内时才移除并 sync，绝不清空无关/手动侧栏。
$execute unless data storage rims:ui stack[{owner:"$(owner)"}] run return 0
$data remove storage rims:ui stack[{owner:"$(owner)"}]
function rims:ui/sidebar/sync
