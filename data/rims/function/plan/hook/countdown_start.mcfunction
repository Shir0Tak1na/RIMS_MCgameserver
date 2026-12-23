# 调用当前玩法的「countdown_start」阶段钩子（钩子表见 rims:plan/load）
# 先把目标设成 nop：钩子表如果缺这一项，宁可空跑也不要复用上一阶段的函数 id
data modify storage rims:plan req set value {f:"rims:plan/nop"}
data modify storage rims:plan job set value {h:"countdown_start"}
function rims:plan/_hook with storage rims:plan job
