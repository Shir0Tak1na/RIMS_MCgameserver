# swon 对 trace 的适配：伤害类型文案 + 清掉上一个玩法留下的可选钩子
# trace:data cfg 是全局共享的一份；PUBB 会在自己 load/开局写 hook_kill / hook_float / hook_weapon，
# 如果这里不清，swon 的淘汰公示会跑 PUBB 的 hooks（读 rims_game 的「剩余人数」，还会用 PUBB 的飘字）。
data modify storage trace:data cfg.cause set value {cause_store:"swon:trace",cause_path:"cause"}
data remove storage trace:data cfg.hook_kill
data remove storage trace:data cfg.hook_float
data remove storage trace:data cfg.hook_weapon
# 每局开局把原因退回「环境」，避免上一局的灾名残留
data modify storage swon:trace cause set value "环境"
data modify storage swon:trace env set value "环境"
