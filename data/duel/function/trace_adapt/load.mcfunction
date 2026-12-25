# Duel 对 trace: 伤害追溯层的适配（清掉上一个玩法的 hook，只保留伤害统计）
data modify storage trace:data cfg.cause set value {cause_store:"duel:trace",cause_path:"cause"}
data remove storage trace:data cfg.hook_kill
data remove storage trace:data cfg.hook_float
data remove storage trace:data cfg.hook_weapon
data modify storage duel:trace cause set value "单挑"
